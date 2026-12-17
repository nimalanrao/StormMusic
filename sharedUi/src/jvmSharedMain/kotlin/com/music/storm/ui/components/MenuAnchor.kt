package com.music.storm.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs

/** Platform bridge for continuous hold-and-slide selection across an opened menu. */
interface MenuDragSink {
    fun acquire(token: Any, originScreen: Offset): Boolean
    fun move(token: Any, screenPosition: Offset)
    fun finish(token: Any, screenPosition: Offset?)
}

/**
 * Where the ⋮ or ⋯ that opened a menu sits, so the menu can hang off that
 * button rather than rise from the bottom of the screen.
 *
 * The counterpart to [LongPressOrigin] for a tap: a single slot, written when
 * a finger lands on the button and read by the menu's host in the click that
 * follows. Every ⋮ opens its menu through the same callback a hold does, so
 * the host asks [consume] rather than having bounds threaded through every
 * list. The timestamp keeps a press that never became a click — dragged off,
 * or a scroll that started on the button — from being claimed by a later,
 * unrelated opening.
 */
object MenuAnchor {
    private var bounds: Rect? = null
    private var recordedAt = 0L

    /**
     * Window bounds of the ⋯ / ⋮ button currently morphing into an [IosMenuPopover].
     * While non-null, the matching button hides itself so the morphing container
     * takes over as the single element turning from a circle into the menu card.
     */
    var morphingBounds: Rect? by mutableStateOf(null)

    /**
     * Live morph expansion progress (`0f` = resting icon, `1f` = menu open).
     * Drives smooth blur-fade-out when opening and blur-fade-in when closing
     * without leaving a detached circle behind.
     */
    var morphProgress: Float by mutableFloatStateOf(0f)

    /** Installed by the Android host to bridge hold-to-slide gestures into Glasmio's menu drag layer. */
    @Volatile
    var dragSink: MenuDragSink? = null

    internal fun record(bounds: Rect) {
        this.bounds = bounds
        recordedAt = System.nanoTime()
    }

    /** The button this opening was a tap on, in window coordinates, or null. */
    fun consume(): Rect? {
        val anchor = bounds?.takeIf { System.nanoTime() - recordedAt < FRESH_NANOS }
        bounds = null
        return anchor
    }

    fun matchesMorphAnchor(candidate: Rect): Boolean {
        val active = morphingBounds ?: return false
        return abs(active.center.x - candidate.center.x) < 72f &&
            abs(active.center.y - candidate.center.y) < 72f
    }

    private const val FRESH_NANOS = 3_000_000_000L
}

/**
 * Marks this — a ⋮ or ⋯ button — as what a menu hangs off: its bounds go to
 * [MenuAnchor] the moment it is pressed, without taking the press from the
 * button's own click.
 *
 * When [onHoldOpen] is supplied, pressing and holding opens the menu immediately
 * and keeps the touch live so sliding a finger across the menu rows highlights
 * and selects on release (iOS / Glasmio hold-to-slide gesture).
 */
@Composable
fun Modifier.menuAnchor(
    onHoldOpen: (() -> Unit)? = null,
): Modifier {
    val anchor = remember { AnchorCoordinates() }
    val currentHoldOpen by rememberUpdatedState(onHoldOpen)
    return this
        .onPlaced { anchor.coordinates = it }
        .graphicsLayer {
            val coords = anchor.coordinates?.takeIf { it.isAttached }
            val active = coords != null && MenuAnchor.matchesMorphAnchor(coords.boundsInWindow())
            if (active) {
                val vis = (1f - MenuAnchor.morphProgress).coerceIn(0f, 1f)
                alpha = vis
                val scale = lerp(0.68f, 1f, vis)
                scaleX = scale
                scaleY = scale
                val blurPx = (1f - vis) * 11.dp.toPx()
                renderEffect = if (vis > 0.01f && blurPx > 0.5f) {
                    BlurEffect(blurPx, blurPx, TileMode.Decal)
                } else {
                    null
                }
            } else {
                alpha = 1f
                scaleX = 1f
                scaleY = 1f
                renderEffect = null
            }
        }
        .pointerInput(Unit) {
            val dragThreshold = 4.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val coords = anchor.coordinates?.takeIf { it.isAttached }
                coords?.let { MenuAnchor.record(it.boundsInWindow()) }

                val holdOpen = currentHoldOpen ?: return@awaitEachGesture
                val sink = MenuAnchor.dragSink ?: return@awaitEachGesture
                if (down.type != PointerType.Touch && down.type != PointerType.Stylus) return@awaitEachGesture
                val origin = coords?.localToScreen(down.position)?.takeIf { it.isFinite } ?: return@awaitEachGesture
                val token = Any()
                if (!sink.acquire(token, origin)) return@awaitEachGesture

                var moved = false
                try {
                    var holdPoint = origin
                    val cancelled = withTimeoutOrNull(220L) {
                        while (true) {
                            val changes = awaitPointerEvent(PointerEventPass.Final).changes
                            val pointer = changes.firstOrNull { it.id == down.id } ?: break
                            if (!pointer.pressed || changes.any { it.id != down.id && it.pressed }) break
                            if (pointer.previousPressed && pointer.isConsumed) break
                            holdPoint = anchor.coordinates?.takeIf { it.isAttached }
                                ?.localToScreen(pointer.position)?.takeIf { it.isFinite } ?: break
                            if ((holdPoint - origin).getDistance() > viewConfiguration.touchSlop) break
                        }
                        true
                    } ?: false
                    if (cancelled) return@awaitEachGesture

                    anchor.coordinates?.takeIf { it.isAttached }?.let { MenuAnchor.record(it.boundsInWindow()) }
                    holdOpen()

                    while (true) {
                        val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                        val pointer = changes.firstOrNull { it.id == down.id } ?: break
                        if (pointer.isConsumed || changes.any { it.id != down.id && it.pressed }) break
                        val point = anchor.coordinates?.takeIf { it.isAttached }
                            ?.localToScreen(pointer.position)?.takeIf { it.isFinite }
                        pointer.consume()
                        if (!pointer.pressed) {
                            sink.finish(token, point)
                            break
                        }
                        if (point != null && (moved || (point - holdPoint).getDistance() > dragThreshold)) {
                            moved = true
                            sink.move(token, point)
                        }
                    }
                } finally {
                    sink.finish(token, null)
                }
            }
        }
}

private class AnchorCoordinates {
    var coordinates: LayoutCoordinates? = null
}

/**
 * Leaves this — a row's ⋮ — out of the picture a hold takes of its row (see
 * [longPressMenuClickable]): the lifted row is the thing the menu is about,
 * and a ⋮ on it would offer the very menu already open under it.
 *
 * Not just hidden but given no width for as long as the picture is being
 * taken, so what sat beside it — a duration, a download mark — closes up to
 * the row's edge as it would on a row with no ⋮, instead of stopping short
 * of a blank space. It has to be the outermost of the button's modifiers to
 * do that: a fixed size outside it would hold the width open.
 */
@Composable
fun Modifier.leftOutOfHeldPicture(): Modifier {
    val position = remember { HeldPosition() }
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            // Only read while a hold is being captured, and only the held
            // row's own button is inside what it covers.
            val capturing = LongPressOrigin.capturing
            if (capturing != null && position.center?.let(capturing::contains) == true) {
                layout(0, placeable.height) {}
            } else {
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
        }
        // Kept from the last time it was placed: while collapsed it isn't.
        .onPlaced { position.center = it.boundsInWindow().center }
}

private class HeldPosition {
    var center: Offset? = null
}
