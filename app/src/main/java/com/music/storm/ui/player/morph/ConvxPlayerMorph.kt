package com.music.storm.ui.player.morph

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.RoundedCorner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.music.storm.ui.rememberIsForeground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Ported directly from Convx's shared mini-player-to-fullscreen container & artwork morph engine
 * (`PlayerMorphGeometry`, `PlayerMorphLayers`, `PlayerContainerMorph`, `PlayerArtworkMorph`,
 * `BottomSheet`, `PlayerHostEffects`, `FlingProjection`, `ScreenCorners`).
 *
 * Instead of presenting the fullscreen player in a separate ModalBottomSheet dialog layer on top
 * of the mini player, this engine records the mini player pill and the fullscreen player in the
 * same root window and morphs the single container smoothly between the pill's bounds and the
 * full screen.
 */

internal const val PLAYER_MORPH_ARTWORK_VERTICAL_LINEAR_WEIGHT = 0.4f
internal const val PLAYER_MORPH_CORNER_EXPANSION_PROGRESS_BAND = 0.02f
internal const val PLAYER_MORPH_INPUT_MINI_END_PROGRESS = 0.2f
internal const val PLAYER_MORPH_LAYER_HANDOFF_PROGRESS = 0.2f
internal const val PLAYER_MORPH_MINI_FADE_END = 0.3f
internal const val PLAYER_MORPH_CONTENT_APPEAR_START = 0.1f
internal const val PLAYER_MORPH_CONTENT_APPEAR_END = 0.6f
internal const val PLAYER_MORPH_FLING_THRESHOLD_PX_PER_SECOND = 250f
private const val PLAYER_MORPH_FLING_DECELERATION_RATE = 0.998f

private const val PLAYER_SHEET_STIFFNESS = 380f
private const val PLAYER_SHEET_LANDING_DAMPING = 0.90f
private const val PLAYER_LANDING_DAMPING = 0.86f
private const val PLAYER_LANDING_STIFFNESS = 280f
private val PLAYER_LANDING_MAX_DIP = 6.dp
private const val LANDING_SQUASH = 0.04f
private const val LANDING_SPREAD = 0.015f
private const val PREDICTIVE_BACK_TRAVEL = 0.35f
private val FALLBACK_SCREEN_CORNER_RADIUS = 28.dp

enum class PlayerMorphInputOwner { MINI, FULL, NONE }

data class PlayerMorphCornerRadii(
    val topStart: Float,
    val topEnd: Float,
    val bottomEnd: Float,
    val bottomStart: Float,
) {
    companion object {
        fun uniform(cornerRadius: Float) = PlayerMorphCornerRadii(
            topStart = cornerRadius,
            topEnd = cornerRadius,
            bottomEnd = cornerRadius,
            bottomStart = cornerRadius,
        )
    }
}

object PlayerMorphGeometry {
    fun sanitizeProgress(progress: Float): Float =
        if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)

    fun easeInCubic(value: Float): Float {
        val f = sanitizeProgress(value)
        return f * f * f
    }

    fun easeOutCubic(value: Float): Float {
        val inv = 1f - sanitizeProgress(value)
        return 1f - inv * inv * inv
    }

    fun containerRect(
        source: Rect,
        target: Rect,
        progress: Float,
        closing: Boolean = false,
    ): Rect {
        val f = sanitizeProgress(progress)
        if (!closing) {
            return Rect(
                left = lerp(source.left, target.left, f),
                top = lerp(source.top, target.top, f),
                right = lerp(source.right, target.right, f),
                bottom = lerp(source.bottom, target.bottom, f),
            )
        }
        // Apple app-close V-shape funnel: as progress drops 1 -> 0, the horizontal
        // edges taper inward rapidly along a concave V curve toward the pill's center
        // while top & bottom arc smoothly down into the pill slot.
        val u = 1f - f
        val vTaper = u.pow(0.58f).coerceIn(0f, 1f)
        val topDrop = lerp(target.top, source.top, u)
        val bottomDrop = lerp(target.bottom, source.bottom, easeInCubic(u) * 0.35f + u * 0.65f)
        val centerX = lerp(target.center.x, source.center.x, vTaper)
        val halfW = (lerp(target.width, source.width, vTaper) * 0.5f).coerceAtLeast(1f)
        return Rect(
            left = centerX - halfW,
            top = topDrop,
            right = centerX + halfW,
            bottom = bottomDrop.coerceAtLeast(topDrop + 1f),
        )
    }

    fun miniTitleShift(sourcePlayerBounds: Rect, animatedPlayerBounds: Rect): Float =
        sourcePlayerBounds.left - animatedPlayerBounds.left

    fun miniControlsShift(
        sourcePlayerBounds: Rect,
        animatedPlayerBounds: Rect,
        controlsBounds: Rect,
    ): Float {
        val sourceRightInset = sourcePlayerBounds.right - controlsBounds.right
        return animatedPlayerBounds.right - sourceRightInset - controlsBounds.right
    }

    fun artworkWindow(source: Rect, target: Rect, progress: Float): Rect {
        val f = sanitizeProgress(progress)
        val centerX = lerp(source.center.x, target.center.x, easeOutCubic(f))
        val centerY = lerp(
            source.center.y,
            target.center.y,
            lerp(easeInCubic(f), f, PLAYER_MORPH_ARTWORK_VERTICAL_LINEAR_WEIGHT),
        )
        val halfWidth = lerp(source.width, target.width, f).coerceAtLeast(1f) / 2f
        val halfHeight = lerp(source.height, target.height, f).coerceAtLeast(1f) / 2f
        return Rect(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth, centerY + halfHeight)
    }

    fun cornerRadii(
        source: PlayerMorphCornerRadii,
        target: PlayerMorphCornerRadii,
        progress: Float,
    ): PlayerMorphCornerRadii {
        val f = sanitizeProgress(progress)
        fun interpolate(s: Float, t: Float): Float = if (f < 1f) lerp(s, t, f) else 0f
        return PlayerMorphCornerRadii(
            topStart = interpolate(source.topStart, target.topStart),
            topEnd = interpolate(source.topEnd, target.topEnd),
            bottomEnd = interpolate(source.bottomEnd, target.bottomEnd),
            bottomStart = interpolate(source.bottomStart, target.bottomStart),
        )
    }

    fun cornerRadius(
        collapsedCornerRadius: Float,
        expandedCornerRadius: Float,
        progress: Float,
        screenCornerExpansionProgress: Float,
    ): Float {
        val f = sanitizeProgress(progress)
        val collapsed = collapsedCornerRadius.takeIf(Float::isFinite) ?: 0f
        val expanded = expandedCornerRadius.takeIf(Float::isFinite) ?: 0f
        val transitionRadius = lerp(collapsed, expanded, f)
        val settled = (
            (f - (1f - PLAYER_MORPH_CORNER_EXPANSION_PROGRESS_BAND)) /
                PLAYER_MORPH_CORNER_EXPANSION_PROGRESS_BAND
            ).coerceIn(0f, 1f)
        val expansion = sanitizeProgress(screenCornerExpansionProgress) * settled
        return lerp(transitionRadius, 0f, expansion)
    }

    fun miniContentAlpha(progress: Float): Float =
        1f - easeOutCubic((sanitizeProgress(progress) / PLAYER_MORPH_MINI_FADE_END).coerceIn(0f, 1f))

    fun pageAlpha(progress: Float): Float = easeInCubic(
        (
            (sanitizeProgress(progress) - PLAYER_MORPH_CONTENT_APPEAR_START) /
                (PLAYER_MORPH_CONTENT_APPEAR_END - PLAYER_MORPH_CONTENT_APPEAR_START)
            ).coerceIn(0f, 1f),
    )

    fun backgroundAlpha(progress: Float): Float =
        easeInCubic((sanitizeProgress(progress) / PLAYER_MORPH_LAYER_HANDOFF_PROGRESS).coerceIn(0f, 1f))

    fun inputOwner(
        targetOpen: Boolean,
        isDragging: Boolean,
        dragStartedFromMiniPlayer: Boolean,
        progress: Float,
        sharedLayersReady: Boolean,
    ): PlayerMorphInputOwner {
        val safeProgress = sanitizeProgress(progress)
        return when {
            isDragging -> if (dragStartedFromMiniPlayer) PlayerMorphInputOwner.MINI else PlayerMorphInputOwner.FULL
            !targetOpen && safeProgress <= PLAYER_MORPH_INPUT_MINI_END_PROGRESS -> PlayerMorphInputOwner.MINI
            sharedLayersReady || (targetOpen && safeProgress >= 1f) -> PlayerMorphInputOwner.FULL
            else -> PlayerMorphInputOwner.NONE
        }
    }
}

private fun projectMomentum(
    velocityPxPerSec: Float,
    decelerationRate: Float = PLAYER_MORPH_FLING_DECELERATION_RATE,
): Float {
    if (velocityPxPerSec == 0f) return 0f
    return (velocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)
}

internal fun nearestProjectedSnap(
    current: Float,
    velocityPxPerSec: Float,
    snapPoints: List<Float>,
    decelerationRate: Float = PLAYER_MORPH_FLING_DECELERATION_RATE,
): Float? {
    if (snapPoints.isEmpty()) return null
    val projected = current + projectMomentum(velocityPxPerSec, decelerationRate)
    var best = snapPoints[0]
    var bestDist = abs(best - projected)
    for (i in 1..snapPoints.lastIndex) {
        val d = abs(snapPoints[i] - projected)
        if (d < bestDist || (d == bestDist && (snapPoints[i] - current) * velocityPxPerSec > (best - current) * velocityPxPerSec)) {
            best = snapPoints[i]
            bestDist = d
        }
    }
    return best
}

internal class MorphSlot<T : Any> {
    private val owners = LinkedHashMap<Any, T>()
    private val state = mutableStateOf<T?>(null)
    val value: T? get() = state.value

    fun report(owner: Any, value: T) {
        owners.remove(owner)
        owners[owner] = value
        state.value = value
    }

    fun release(owner: Any) {
        owners.remove(owner) ?: return
        state.value = owners.values.lastOrNull()
    }
}

internal data class MorphArtTarget(
    val rect: Rect,
    val radiusPx: Float,
    val travels: Boolean = true,
)

private val miniContainerSlot = MorphSlot<Rect>()
internal val miniPlayerContainerRect: Rect? get() = miniContainerSlot.value

private val miniControlsPlayRect = mutableStateOf<Rect?>(null)
private val miniControlsNextRect = mutableStateOf<Rect?>(null)

internal val miniPlayerControlsRect: Rect?
    get() {
        val play = miniControlsPlayRect.value
        val next = miniControlsNextRect.value
        if (play == null) return next
        if (next == null) return play
        return Rect(
            left = minOf(play.left, next.left),
            top = minOf(play.top, next.top),
            right = maxOf(play.right, next.right),
            bottom = maxOf(play.bottom, next.bottom),
        )
    }

internal val miniArtworkSlot = MorphSlot<MorphArtTarget>()
internal val fullArtworkSlot = MorphSlot<MorphArtTarget>()

object PlayerMorph {
    @JvmField var enabled: Boolean = true
    @JvmField var miniLayer: GraphicsLayer? = null
    @JvmField var miniSurfaceLayer: GraphicsLayer? = null
    @JvmField var fullBackgroundLayer: GraphicsLayer? = null
    @JvmField var fullContentLayer: GraphicsLayer? = null
    @JvmField var miniShadowElevationPx: Float = 0f

    val landing = Animatable(0f)
    var landingActive: Boolean by mutableStateOf(false)
    @JvmField var landingTravelPx: Float = 0f
    @JvmField var landingMaxDipPx: Float = 0f

    fun landingDipPx(): Float {
        val overshoot = landing.value
        if (overshoot >= 0f || landingMaxDipPx <= 0f) return 0f
        return landingMaxDipPx * tanh(-overshoot * landingTravelPx / landingMaxDipPx)
    }

    @JvmField var miniFrameReady: Boolean = false
    @JvmField var fullBackgroundFrameReady: Boolean = false
    @JvmField var fullContentFrameReady: Boolean = false

    var progressProvider: () -> Float by mutableStateOf({ 0f })

    @JvmField var onDragStart: (fromMiniPlayer: Boolean) -> Unit = {}
    @JvmField var onDragDelta: (Float) -> Unit = {}
    @JvmField var onDragEnd: (Float) -> Unit = {}
    @JvmField var onDragCancel: () -> Unit = {}

    val progress: Float get() = progressProvider().coerceIn(0f, 1f)

    @JvmField var targetOpen: Boolean = false
    @JvmField var isDragging: Boolean = false
    @JvmField var dragFromMiniPlayer: Boolean = false

    internal val inputOwner: PlayerMorphInputOwner
        get() = PlayerMorphGeometry.inputOwner(
            targetOpen = targetOpen,
            isDragging = isDragging,
            dragStartedFromMiniPlayer = dragFromMiniPlayer,
            progress = progress,
            sharedLayersReady = sharedLayersReady,
        )

    val miniAcceptsInput: Boolean get() = inputOwner == PlayerMorphInputOwner.MINI

    private val activeState = derivedStateOf {
        val f = progress
        f > 0f && f < 1f && sharedLayersReady
    }

    val active: Boolean get() = activeState.value

    val sharedLayersReady: Boolean
        get() {
            if (!enabled) return false
            if (miniLayer == null || fullContentLayer == null) return false
            if (!miniFrameReady || !fullContentFrameReady) return false
            val mini = miniPlayerContainerRect ?: return false
            return mini.width > 0f && mini.height > 0f
        }
}

@Composable
fun InstallPlayerMorphLayers() {
    val mini = rememberGraphicsLayer()
    val miniSurface = rememberGraphicsLayer()
    val fullBackground = rememberGraphicsLayer()
    val fullContent = rememberGraphicsLayer()
    DisposableEffect(mini, miniSurface, fullBackground, fullContent) {
        PlayerMorph.miniLayer = mini
        PlayerMorph.miniSurfaceLayer = miniSurface
        PlayerMorph.fullBackgroundLayer = fullBackground
        PlayerMorph.fullContentLayer = fullContent
        onDispose {
            PlayerMorph.miniLayer = null
            PlayerMorph.miniSurfaceLayer = null
            PlayerMorph.fullBackgroundLayer = null
            PlayerMorph.fullContentLayer = null
            PlayerMorph.miniFrameReady = false
            PlayerMorph.fullBackgroundFrameReady = false
            PlayerMorph.fullContentFrameReady = false
        }
    }
}

fun Modifier.recordPlayerLayer(
    layer: () -> GraphicsLayer?,
    drawInPlace: () -> Boolean,
    markReady: () -> Unit = {},
    shouldRecord: () -> Boolean = { true },
): Modifier = drawWithContent {
    val target = layer()
    if (target == null) {
        drawContent()
        return@drawWithContent
    }
    val needsCapture = shouldRecord() ||
        target.size.width != size.width.toInt() ||
        target.size.height != size.height.toInt() ||
        target.size.width <= 0 ||
        target.size.height <= 0
    if (!needsCapture && drawInPlace()) {
        drawContent()
        return@drawWithContent
    }
    target.record { this@drawWithContent.drawContent() }
    if (target.size.width > 0 && target.size.height > 0) markReady()
    if (drawInPlace()) {
        target.alpha = 1f
        target.renderEffect = null
        drawLayer(target)
    }
}

@Composable
fun Modifier.miniContainerMorphSource(): Modifier {
    val owner = remember { Any() }
    DisposableEffect(owner) { onDispose { miniContainerSlot.release(owner) } }
    return onGloballyPositioned {
        if (!it.isAttached) return@onGloballyPositioned
        // Only capture resting pill bounds while the player is collapsed so ancestor
        // depth scale and nav-bar sink transforms never corrupt the landing target.
        if (PlayerMorph.progress <= 0.001f && !PlayerMorph.landingActive || miniContainerSlot.value == null) {
            miniContainerSlot.report(owner, it.boundsInRoot())
        }
    }
}

fun Modifier.registerMiniControlsPlayRect(): Modifier = onGloballyPositioned {
    if (it.isAttached && (PlayerMorph.progress <= 0.001f && !PlayerMorph.landingActive || miniControlsPlayRect.value == null)) {
        miniControlsPlayRect.value = it.boundsInRoot()
    }
}

fun Modifier.registerMiniControlsNextRect(): Modifier = onGloballyPositioned {
    if (it.isAttached && (PlayerMorph.progress <= 0.001f && !PlayerMorph.landingActive || miniControlsNextRect.value == null)) {
        miniControlsNextRect.value = it.boundsInRoot()
    }
}

@Composable
fun Modifier.miniArtworkMorphSource(cornerRadiusPx: Float): Modifier {
    val owner = remember { Any() }
    DisposableEffect(owner) { onDispose { miniArtworkSlot.release(owner) } }
    return this
        .onGloballyPositioned {
            if (!it.isAttached) return@onGloballyPositioned
            if (PlayerMorph.progress <= 0.001f && !PlayerMorph.landingActive || miniArtworkSlot.value == null) {
                miniArtworkSlot.report(owner, MorphArtTarget(it.boundsInRoot(), cornerRadiusPx))
            }
        }
        .graphicsLayer {
            alpha = if (PlayerMorph.active && fullArtworkSlot.value?.travels == true) 0f else 1f
        }
}

@Composable
fun Modifier.fullArtworkMorphTarget(
    cornerRadiusPx: Float,
    travels: Boolean = true,
): Modifier {
    val owner = remember { Any() }
    DisposableEffect(owner) { onDispose { fullArtworkSlot.release(owner) } }
    return this
        .onGloballyPositioned {
            if (!it.isAttached || it.boundsInWindow().isEmpty) return@onGloballyPositioned
            fullArtworkSlot.report(owner, MorphArtTarget(it.boundsInRoot(), cornerRadiusPx, travels))
        }
        .graphicsLayer {
            alpha = if (!PlayerMorph.active) 1f else if (travels) 0f else 1f
        }
}

@Composable
fun BoxScope.PlayerMorphHost(
    progress: () -> Float,
    thumbnailUrl: String?,
    containerColor: Color,
    expandedCornerRadius: Dp,
) {
    PlayerContainerMorphOverlay(
        progress = progress,
        color = containerColor,
        expandedCornerRadius = expandedCornerRadius,
    )
    PlayerArtworkMorphOverlay(
        thumbnailUrl = thumbnailUrl,
        progress = progress,
    )
}

@Composable
private fun PlayerContainerMorphOverlay(
    progress: () -> Float,
    color: Color,
    expandedCornerRadius: Dp,
) {
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val clipPath = Path()
                val shadowLayer = obtainGraphicsLayer()
                var flightMini: Rect? = null
                var flightControls: Rect? = null
                onDrawBehind {
                    val fraction = progress().coerceIn(0f, 1f)
                    val landing = fraction <= 0f && PlayerMorph.landingActive
                    if ((fraction <= 0f && !landing) || fraction >= 1f || !PlayerMorph.sharedLayersReady) {
                        flightMini = null
                        flightControls = null
                        return@onDrawBehind
                    }
                    if (flightMini == null) {
                        flightMini = miniContainerSlot.value
                        flightControls = miniPlayerControlsRect
                    }
                    val mini = (if (PlayerMorph.targetOpen) flightMini else miniContainerSlot.value ?: flightMini)
                        ?: return@onDrawBehind
                    val controlsNow = if (PlayerMorph.targetOpen) flightControls else miniPlayerControlsRect ?: flightControls
                    if (mini.width <= 0f || mini.height <= 0f) return@onDrawBehind
                    val miniLayer = PlayerMorph.miniLayer ?: return@onDrawBehind
                    val fullContentLayer = PlayerMorph.fullContentLayer ?: return@onDrawBehind
                    if (fullContentLayer.size.width <= 0) return@onDrawBehind

                    val closing = !PlayerMorph.targetOpen || (PlayerMorph.isDragging && !PlayerMorph.dragFromMiniPlayer)
                    val full = Rect(0f, 0f, size.width, size.height)
                    val rect = if (landing) {
                        landingCardRect(mini)
                    } else {
                        PlayerMorphGeometry.containerRect(mini, full, fraction, closing = closing)
                    }
                    val radius = if (landing) {
                        rect.height / 2f
                    } else {
                        val cornerProgress = if (closing) {
                            1f - (1f - fraction).pow(0.65f)
                        } else {
                            fraction
                        }
                        PlayerMorphGeometry.cornerRadii(
                            source = PlayerMorphCornerRadii.uniform(mini.height / 2f),
                            target = PlayerMorphCornerRadii.uniform(expandedCornerRadius.toPx()),
                            progress = cornerProgress,
                        ).topStart
                    }

                    val shadowAlpha = if (PlayerMorph.targetOpen) {
                        1f - PlayerMorphGeometry.backgroundAlpha(fraction)
                    } else {
                        ((1f - fraction) * 1.4f).coerceIn(0f, 0.85f)
                    }
                    if (shadowAlpha > 0f && PlayerMorph.miniShadowElevationPx > 0f) {
                        val rw = rect.width.roundToInt().coerceAtLeast(1)
                        val rh = rect.height.roundToInt().coerceAtLeast(1)
                        shadowLayer.topLeft = IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
                        shadowLayer.setRoundRectOutline(Offset.Zero, rect.size, radius)
                        shadowLayer.shadowElevation = PlayerMorph.miniShadowElevationPx * shadowAlpha
                        shadowLayer.record(IntSize(rw, rh)) { }
                        drawLayer(shadowLayer)
                    }

                    clipPath.reset()
                    clipPath.addRoundRect(RoundRect(rect, CornerRadius(radius, radius)))
                    clipPath(clipPath) {
                        translate(left = rect.left, top = rect.top) {
                            // 1. Mini pill surface stretches seamlessly as the morphing card's starting skin
                            val plateAlpha = 1f - PlayerMorphGeometry.backgroundAlpha(fraction)
                            if (plateAlpha > 0f) {
                                val surface = PlayerMorph.miniSurfaceLayer
                                if (surface != null && surface.size.width > 0 && surface.size.height > 0) {
                                    surface.alpha = plateAlpha
                                    scale(
                                        scaleX = rect.width / surface.size.width,
                                        scaleY = rect.height / surface.size.height,
                                        pivot = Offset.Zero,
                                    ) { drawLayer(surface) }
                                } else {
                                    drawRect(color = color, size = rect.size, alpha = plateAlpha)
                                }
                            }
                            // 2. Tracked mini content (title anchored, controls glide outward)
                            if (miniLayer.size.width > 0 && fraction < PLAYER_MORPH_MINI_FADE_END) {
                                miniLayer.alpha = PlayerMorphGeometry.miniContentAlpha(fraction)
                                miniLayer.renderEffect = null
                                if (landing) {
                                    scale(
                                        scaleX = rect.width / miniLayer.size.width,
                                        scaleY = rect.height / miniLayer.size.height,
                                        pivot = Offset.Zero,
                                    ) { drawLayer(miniLayer) }
                                } else {
                                    drawTrackedMiniLayer(
                                        miniLayer = miniLayer,
                                        mini = mini,
                                        container = rect,
                                        controls = controlsNow,
                                    )
                                }
                            }
                            // 3. Fullscreen player fills the expanding container directly
                            val scaleFactor = if (size.width > 0f) rect.width / size.width else 1f
                            if (fraction > 0f) {
                                // Solid backdrop plate behind the incoming player so it never reads transparent
                                drawRect(
                                    color = Color(0xFF0A0A0A),
                                    size = rect.size,
                                    alpha = PlayerMorphGeometry.backgroundAlpha(fraction),
                                )
                                fullContentLayer.alpha = PlayerMorphGeometry.backgroundAlpha(fraction).coerceAtLeast(
                                    PlayerMorphGeometry.pageAlpha(fraction),
                                )
                                fullContentLayer.renderEffect = null
                                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                                    drawLayer(fullContentLayer)
                                }
                            }
                        }
                    }
                }
            },
    )
}

private fun landingCardRect(mini: Rect): Rect {
    val dip = PlayerMorph.landingDipPx()
    val maxDip = PlayerMorph.landingMaxDipPx
    val squash = if (maxDip > 0f) (dip / maxDip).coerceIn(-1f, 1f) else 0f
    val height = mini.height * (1f - LANDING_SQUASH * squash)
    val width = mini.width * (1f + LANDING_SPREAD * squash)
    val bottom = mini.bottom + dip
    val centerX = mini.center.x
    return Rect(centerX - width / 2f, bottom - height, centerX + width / 2f, bottom)
}

private fun DrawScope.drawTrackedMiniLayer(
    miniLayer: GraphicsLayer,
    mini: Rect,
    container: Rect,
    controls: Rect?,
) {
    if (controls == null || controls.width <= 0f || controls.height <= 0f) {
        drawLayer(miniLayer)
        return
    }
    val split = controls.left - mini.left
    val titleShift = PlayerMorphGeometry.miniTitleShift(mini, container)
    val edgeShift = PlayerMorphGeometry.miniControlsShift(mini, container, controls)
    clipRect(right = titleShift + split) {
        withTransform({ translate(left = titleShift, top = 0f) }) {
            drawLayer(miniLayer)
        }
    }
    clipRect(left = titleShift + split + edgeShift) {
        withTransform({ translate(left = titleShift + edgeShift, top = 0f) }) {
            drawLayer(miniLayer)
        }
    }
}

@Composable
private fun PlayerArtworkMorphOverlay(
    thumbnailUrl: String?,
    progress: () -> Float,
) {
    val flying = PlayerMorph.active
    val (liveMini, liveFull) = if (flying) {
        miniArtworkSlot.value to fullArtworkSlot.value
    } else {
        Snapshot.withoutReadObservation {
            miniArtworkSlot.value to fullArtworkSlot.value
        }
    }
    val frozen = remember(flying) { if (flying) liveMini to liveFull else null }
    val mini = if (PlayerMorph.targetOpen) frozen?.first ?: liveMini else liveMini ?: frozen?.first
    val full = frozen?.second ?: liveFull
    if (mini == null || full == null || !full.travels || thumbnailUrl == null) return
    if (mini.rect.width <= 0f || mini.rect.height <= 0f || full.rect.width <= 0f || full.rect.height <= 0f) return

    val target = full.rect
    val side = maxOf(target.width, target.height)
    val density = LocalDensity.current
    val sideDp = with(density) { side.toDp() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (target.center.x - side / 2f).roundToInt(),
                    (target.center.y - side / 2f).roundToInt(),
                )
            }
            .size(sideDp)
            .graphicsLayer {
                val fraction = progress().coerceIn(0f, 1f)
                if (fraction <= 0f || fraction >= 1f || !PlayerMorph.active) {
                    alpha = 0f
                    return@graphicsLayer
                }
                alpha = 1f
                val window = PlayerMorphGeometry.artworkWindow(mini.rect, target, fraction)
                val imageSide = lerp(maxOf(mini.rect.width, mini.rect.height), side, fraction)
                val s = imageSide / side
                transformOrigin = TransformOrigin.Center
                scaleX = s
                scaleY = s
                translationX = window.center.x - target.center.x
                translationY = window.center.y - target.center.y
                val radius = lerp(mini.radiusPx, full.radiusPx, fraction)
                shape = CenteredWindowShape(
                    windowWidth = window.width / s,
                    windowHeight = window.height / s,
                    radius = radius / s,
                )
                clip = true
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(thumbnailUrl)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(sideDp),
        )
    }
}

private class CenteredWindowShape(
    private val windowWidth: Float,
    private val windowHeight: Float,
    private val radius: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val left = (size.width - windowWidth) / 2f
        val top = (size.height - windowHeight) / 2f
        val r = radius.coerceIn(0f, minOf(windowWidth, windowHeight) / 2f)
        return Outline.Rounded(
            RoundRect(left, top, left + windowWidth, top + windowHeight, CornerRadius(r, r)),
        )
    }
}

@Composable
fun rememberScreenCornerRadius(): Dp {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(view, context) {
        val activity = context.findActivity()
        val fillsScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && activity != null) {
            val current = activity.windowManager.currentWindowMetrics.bounds
            val maximum = activity.windowManager.maximumWindowMetrics.bounds
            !activity.isInMultiWindowMode &&
                !activity.isInPictureInPictureMode &&
                current.width() >= maximum.width() &&
                current.height() >= maximum.height()
        } else {
            true
        }
        if (!fillsScreen) return@remember 0.dp
        val physicalPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            listOfNotNull(
                insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius,
                insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius,
            ).maxOrNull()
        } else {
            null
        }
        if (physicalPx != null && physicalPx > 0) with(density) { physicalPx.toDp() }
        else FALLBACK_SCREEN_CORNER_RADIUS
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Stable
class ConvxPlayerSheetState(
    draggableState: DraggableState,
    private val coroutineScope: CoroutineScope,
    private val animatable: Animatable<Dp, AnimationVector1D>,
    val collapsedBound: Dp,
    val expandedBound: Dp,
    private val density: Density,
) : DraggableState by draggableState {
    var isDragging by mutableStateOf(false)
        private set

    var targetOpen by mutableStateOf(false)
        private set

    val value by animatable.asState()

    val isCollapsed by derivedStateOf { value <= collapsedBound }
    val isExpanded by derivedStateOf { value >= expandedBound }

    val progress by derivedStateOf {
        val total = (expandedBound - collapsedBound).value
        if (total <= 0f) 0f else ((animatable.value - collapsedBound).value / total).coerceIn(0f, 1f)
    }

    var onCollapseLanded: ((velocityDpPerSec: Float) -> Unit)? = null
    var onCollapseArmed: ((armed: Boolean) -> Unit)? = null
    private var collapseGeneration = 0

    fun onDragStart(fromMiniPlayer: Boolean) {
        isDragging = true
        PlayerMorph.isDragging = true
        PlayerMorph.dragFromMiniPlayer = fromMiniPlayer
    }

    private fun endDragState() {
        isDragging = false
        PlayerMorph.isDragging = false
    }

    private fun publishTarget(open: Boolean) {
        targetOpen = open
        PlayerMorph.targetOpen = open
    }

    private fun collapseSpring() = spring<Dp>(
        dampingRatio = if (onCollapseLanded != null) PLAYER_SHEET_LANDING_DAMPING else Spring.DampingRatioNoBouncy,
        stiffness = PLAYER_SHEET_STIFFNESS,
    )

    fun collapse(animationSpec: AnimationSpec<Dp>, initialVelocity: Dp = 0.dp) {
        publishTarget(false)
        coroutineScope.launch {
            val generation = ++collapseGeneration
            onCollapseArmed?.invoke(true)
            var landed = false
            try {
                val result = animatable.animateTo(collapsedBound, animationSpec, initialVelocity)
                if (result.endReason == AnimationEndReason.BoundReached) {
                    landed = true
                    onCollapseLanded?.invoke(result.endState.velocity.value)
                }
            } finally {
                if (!landed && generation == collapseGeneration) onCollapseArmed?.invoke(false)
            }
        }
    }

    fun expand(animationSpec: AnimationSpec<Dp>, initialVelocity: Dp = 0.dp) {
        publishTarget(true)
        coroutineScope.launch {
            animatable.animateTo(expandedBound, animationSpec, initialVelocity)
        }
    }

    fun collapseSoft() {
        endDragState()
        collapse(collapseSpring())
    }

    fun expandSoft() {
        endDragState()
        expand(
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = PLAYER_SHEET_STIFFNESS,
            ),
        )
    }

    fun snapTo(target: Dp) {
        endDragState()
        publishTarget(target >= expandedBound)
        coroutineScope.launch { animatable.snapTo(target) }
    }

    fun previewBack(fraction: Float) {
        val eased = 1f - (1f - fraction.coerceIn(0f, 1f)).pow(2)
        val target = expandedBound - (expandedBound - collapsedBound) * (PREDICTIVE_BACK_TRAVEL * eased)
        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
            animatable.snapTo(target)
        }
    }

    fun performFling(velocityPxPerSec: Float) {
        endDragState()
        if (velocityPxPerSec > PLAYER_MORPH_FLING_THRESHOLD_PX_PER_SECOND) {
            expand(
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = PLAYER_SHEET_STIFFNESS),
                initialVelocity = with(density) { velocityPxPerSec.toDp() },
            )
        } else if (velocityPxPerSec < -PLAYER_MORPH_FLING_THRESHOLD_PX_PER_SECOND) {
            collapse(
                collapseSpring(),
                initialVelocity = with(density) { velocityPxPerSec.toDp() },
            )
        } else {
            val currentPx = with(density) { value.toPx() }
            val collapsedPx = with(density) { collapsedBound.toPx() }
            val expandedPx = with(density) { expandedBound.toPx() }
            val picked = nearestProjectedSnap(currentPx, velocityPxPerSec, listOf(collapsedPx, expandedPx))
            if (picked != null && picked >= expandedPx) expandSoft() else collapseSoft()
        }
    }
}

@Composable
fun rememberConvxPlayerSheetState(
    expandedBound: Dp,
    collapsedBound: Dp = 0.dp,
): ConvxPlayerSheetState {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var wasExpanded by rememberSaveable { mutableStateOf(false) }

    val state = remember(expandedBound, collapsedBound, scope) {
        val initial = if (wasExpanded) expandedBound else collapsedBound
        val animatable = Animatable(initial, Dp.VectorConverter)
        animatable.updateBounds(collapsedBound.coerceAtMost(expandedBound), null)
        ConvxPlayerSheetState(
            draggableState = DraggableState { delta ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    val next = animatable.value - with(density) { delta.toDp() }
                    animatable.snapTo(next.coerceIn(collapsedBound, expandedBound))
                }
            },
            coroutineScope = scope,
            animatable = animatable,
            collapsedBound = collapsedBound,
            expandedBound = expandedBound,
            density = density,
        )
    }
    LaunchedEffect(state.targetOpen) {
        wasExpanded = state.targetOpen
    }
    return state
}

private var landingGeneration = 0

@Composable
fun ConvxPlayerMorphHostEffects(state: ConvxPlayerSheetState) {
    val landingScope = rememberCoroutineScope()
    val density = LocalDensity.current
    DisposableEffect(state) {
        PlayerMorph.progressProvider = { state.progress }
        PlayerMorph.onDragStart = { fromMini -> state.onDragStart(fromMini) }
        PlayerMorph.onDragDelta = { state.dispatchRawDelta(it) }
        PlayerMorph.onDragEnd = { state.performFling(it) }
        PlayerMorph.onDragCancel = { state.performFling(0f) }
        state.onCollapseArmed = { armed ->
            if (armed && PlayerMorph.sharedLayersReady) {
                landingGeneration++
                PlayerMorph.landingActive = true
            } else if (!armed) {
                PlayerMorph.landingActive = false
            }
        }
        state.onCollapseLanded = { velocityDp ->
            landingScope.launch(start = CoroutineStart.UNDISPATCHED) {
                playPillLanding(velocityDp, state, density)
            }
        }
        onDispose {
            PlayerMorph.progressProvider = { 0f }
            PlayerMorph.onDragStart = {}
            PlayerMorph.onDragDelta = {}
            PlayerMorph.onDragEnd = {}
            PlayerMorph.onDragCancel = {}
            state.onCollapseLanded = null
            state.onCollapseArmed = null
            PlayerMorph.landingActive = false
        }
    }
}

private suspend fun playPillLanding(
    sheetVelocityDp: Float,
    state: ConvxPlayerSheetState,
    density: Density,
) {
    val generation = landingGeneration
    val pill = miniPlayerContainerRect
    val rangeDp = (state.expandedBound - state.collapsedBound).value
    val progressVelocity = if (rangeDp > 0f) sheetVelocityDp / rangeDp else 0f
    if (pill == null || !PlayerMorph.landingActive || progressVelocity >= 0f) {
        if (landingGeneration == generation) PlayerMorph.landingActive = false
        return
    }
    val fullHeightPx = with(density) { state.expandedBound.toPx() }
    PlayerMorph.landingTravelPx = pill.center.y - fullHeightPx / 2f
    PlayerMorph.landingMaxDipPx = with(density) { PLAYER_LANDING_MAX_DIP.toPx() }
    try {
        PlayerMorph.landing.snapTo(0f)
        PlayerMorph.landing.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = PLAYER_LANDING_DAMPING,
                stiffness = PLAYER_LANDING_STIFFNESS,
            ),
            initialVelocity = progressVelocity,
        )
    } finally {
        if (landingGeneration == generation) PlayerMorph.landingActive = false
    }
}

/**
 * In-window Convx-style morphing player sheet. Lives directly inside the root app Box (NOT a
 * separate ModalBottomSheet dialog layer), so the mini player pill itself morphs into fullscreen.
 */
@Composable
fun ConvxPlayerMorphSheet(
    state: ConvxPlayerSheetState,
    thumbnailUrl: String?,
    containerColor: Color,
    morphEnabled: Boolean,
    handleBack: Boolean = true,
    keepContentComposed: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val expandedCornerRadius = rememberScreenCornerRadius()
    val foreground = rememberIsForeground()
    // When returning from background, Android tears down HWUI surfaces; force fresh layer captures
    // on the next morph so neither the player nor the mini-pill ever composites a blank layer.
    LaunchedEffect(foreground) {
        if (foreground) {
            PlayerMorph.fullContentFrameReady = false
            PlayerMorph.miniFrameReady = false
        }
    }
    var hasBeenShown by remember { mutableStateOf(false) }
    if (!state.isCollapsed) hasBeenShown = true
    if (keepContentComposed) {
        LaunchedEffect(Unit) {
            delay(500)
            hasBeenShown = true
        }
    }

    val cornerExpansion = remember { Animatable(0f) }
    LaunchedEffect(state.isExpanded) {
        cornerExpansion.animateTo(
            targetValue = if (state.isExpanded) 1f else 0f,
            animationSpec = spring(dampingRatio = 1f, stiffness = 550f),
        )
    }

    if (handleBack && !state.isCollapsed) {
        PredictiveBackHandler { events ->
            try {
                events.collect { event -> state.previewBack(event.progress) }
                state.collapseSoft()
            } catch (e: CancellationException) {
                state.expandSoft()
                throw e
            }
        }
    }

    if (!state.isCollapsed || (keepContentComposed && hasBeenShown)) {
        val visibleForTouch = !state.isCollapsed
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = if (morphEnabled && PlayerMorph.active) {
                        0f
                    } else {
                        (state.expandedBound - state.value).toPx()
                    }
                    val cornerRadius = if (morphEnabled && PlayerMorph.active) {
                        0f
                    } else {
                        PlayerMorphGeometry.cornerRadius(
                            collapsedCornerRadius = 16.dp.toPx(),
                            expandedCornerRadius = expandedCornerRadius.toPx(),
                            progress = state.progress,
                            screenCornerExpansionProgress = cornerExpansion.value,
                        )
                    }
                    if (cornerRadius > 0.5f) {
                        shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
                        clip = true
                    }
                }
                .then(
                    if (visibleForTouch) {
                        Modifier.pointerInput(state) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { state.onDragStart(fromMiniPlayer = false) },
                                onVerticalDrag = { change, dragAmount ->
                                    velocityTracker.addPointerInputChange(change)
                                    state.dispatchRawDelta(dragAmount)
                                },
                                onDragCancel = {
                                    velocityTracker.resetTracking()
                                    state.performFling(0f)
                                },
                                onDragEnd = {
                                    val velocity = -velocityTracker.calculateVelocity().y
                                    velocityTracker.resetTracking()
                                    state.performFling(velocity)
                                },
                            )
                        }
                    } else {
                        Modifier.clearAndSetSemantics {}
                    },
                )
                .then(
                    if (morphEnabled) {
                        Modifier.recordPlayerLayer(
                            layer = { PlayerMorph.fullContentLayer },
                            drawInPlace = { !PlayerMorph.active && !state.isCollapsed },
                            markReady = { PlayerMorph.fullContentFrameReady = true },
                            shouldRecord = {
                                PlayerMorph.active ||
                                    state.isDragging ||
                                    PlayerMorph.landingActive ||
                                    !PlayerMorph.fullContentFrameReady
                            },
                        )
                    } else {
                        Modifier.graphicsLayer {
                            alpha = if (state.isCollapsed) 0f else 1f
                        }
                    },
                ),
            content = content,
        )
    }

    // Sibling morph overlay in unshifted root coordinates
    if (morphEnabled) {
        Box(modifier = Modifier.fillMaxSize()) {
            PlayerMorphHost(
                progress = { state.progress },
                thumbnailUrl = thumbnailUrl,
                containerColor = containerColor,
                expandedCornerRadius = expandedCornerRadius,
            )
        }
    }
}
