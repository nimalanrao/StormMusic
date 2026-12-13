package com.music.storm.ui.player.studio

import android.util.SparseArray
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.storm.data.settings.PlayerTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** Selector display name matching Images 3–5 ("Flagship", "iPod", "Poster"). */
fun PlayerTheme.studioDisplayName(): String = when (this) {
    PlayerTheme.DEFAULT -> "Flagship"
    PlayerTheme.CLASSIC_POD -> "iPod"
    PlayerTheme.POSTER -> "Poster"
}

/** 1:1 Mochy selector card geometry at progress [e] (0 = full player, 1 = cards). */
internal class CardGeometry(val e: Float, val w: Float, val h: Float, gapPx: Float) {
    val scale = 1f + (cardScaleFor(w, h) - 1f) * e
    val stride = w * scale + gapPx
    val centerY = h / 2f + (cardCenterYFor(w, h) * h - h / 2f) * e
    val cardW = w * scale
    val cardH = h * scale
    fun centerX(page: Int, position: Float) = w / 2f + (page - position) * stride
    fun visible(page: Int, position: Float) = abs(centerX(page, position) - w / 2f) < w / 2f + cardW / 2f
}

private val SelectorCornerShapes = SparseArray<CornerBasedShape>()

private fun cachedCornerShape(radiusPx: Float): CornerBasedShape {
    val key = (radiusPx.coerceAtLeast(0f) * 2f).roundToInt()
    return SelectorCornerShapes.get(key)
        ?: RoundedCornerShape(key / 2f).also { SelectorCornerShapes.put(key, it) }
}

/**
 * 1:1 port of Mochy's [studioSheetLayer]: smoothly shrinks the live player into its
 * carousel card and follows the horizontal selector scroll.
 */
fun Modifier.studioSheetLayer(studio: PlayerStudioState): Modifier = graphicsLayer {
    val e = studio.selector.value
    if (e <= 0.0005f) return@graphicsLayer
    val w = size.width
    val h = size.height
    val gap = CardGap.toPx()
    val g = CardGeometry(e, w, h, gap)
    scaleX = g.scale
    scaleY = g.scale
    translationX = g.centerX(studio.livePage, studio.page.value) - w / 2f
    translationY = g.centerY - h / 2f
    val corner = CardCorner.toPx() * e.coerceIn(0f, 1f)
    shape = cachedCornerShape(corner / g.scale.coerceAtLeast(0.01f))
    clip = true
}

/**
 * 1:1 port of Mochy's [PlayerSelectorOverlay] (Images 3–5):
 * - Shrunk live player card + optimized live previews of the other styles
 * - 1px hairline border on every card
 * - Top "<" circle back button + "Styles" title + vertical-sliding style name
 * - Pagination dots + "Edit" and "Set" pill buttons
 * - Horizontal flick/swipe, tap-to-center / tap-to-set, and vertical pull-down to sink back
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PlayerSelectorOverlay(
    studio: PlayerStudioState,
    styles: List<PlayerTheme>,
    onSet: (Int, Float) -> Unit,
    onEdit: (Int) -> Unit,
    previewContent: @Composable (PlayerTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by remember(studio) {
        derivedStateOf { studio.selector.value > 0.0005f || studio.stage == StudioStage.SELECTOR }
    }
    if (!shown) return
    val active = studio.stage == StudioStage.SELECTOR
    // Only allow tapping cards / Edit / Set / Back once the open & swipe animations
    // are completely DONE, preventing accidental taps while the menu is still animating.
    val interactiveReady by remember(studio) {
        derivedStateOf {
            studio.stage == StudioStage.SELECTOR &&
                studio.selector.value >= 0.985f &&
                !studio.selector.settling &&
                !studio.page.settling
        }
    }
    if (active) BackHandler { if (interactiveReady) studio.back() }

    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val currentOnSet by rememberUpdatedState(onSet)
    val columnCount = styles.size
    val lastColumn = (columnCount - 1).coerceAtLeast(0)
    val focused by remember(studio, lastColumn) {
        derivedStateOf { studio.page.value.roundToInt().coerceIn(0, lastColumn) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val gapPx = with(density) { CardGap.toPx() }
        fun geometry() = CardGeometry(studio.selector.value, w, h, gapPx)
        val restingBottomPx = CardGeometry(1f, w, h, gapPx).let { it.centerY + it.cardH / 2f }
        val cardsTopPx = with(density) { (statusTop + 50.dp).toPx() }
        val cardsBottomPx = restingBottomPx + with(density) { 18.dp.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!active) Modifier else Modifier.pointerInput(columnCount, w, h, cardsTopPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tracker = VelocityTracker()
                            tracker.addPointerInputChange(down)
                            val column = focused
                            val caught = studio.page.settling
                            studio.page.stop()
                            val startPage = studio.page.value
                            var dx = 0f
                            var dy = 0f
                            var mode = 0 // 0 undecided, 1 horizontal, 2 vertical sink
                            var released = false
                            val resting = CardGeometry(1f, w, h, gapPx)
                            val sinkRange = h * 0.9f
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    released = true
                                    break
                                }
                                val delta = change.positionChangeIgnoreConsumed()
                                dx += delta.x
                                dy += delta.y
                                tracker.addPointerInputChange(change)
                                if (mode == 0 && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                                    mode = if (abs(dx) >= abs(dy)) 1 else 2
                                }
                                if (mode == 1) {
                                    change.consume()
                                    val raw = startPage - dx / resting.stride
                                    studio.page.value = when {
                                        raw < 0f -> raw * 0.3f
                                        raw > lastColumn -> lastColumn + (raw - lastColumn) * 0.3f
                                        else -> raw
                                    }
                                } else if (mode == 2) {
                                    change.consume()
                                    if (dy > 0f) {
                                        studio.selector.value = (1f - dy / sinkRange).coerceIn(0f, 1f)
                                    } else {
                                        studio.selector.value = 1f
                                    }
                                }
                            }
                            val velocity = tracker.calculateVelocity()
                            when (mode) {
                                0 -> if (released) {
                                    if (!interactiveReady) return@awaitEachGesture
                                    if (caught) {
                                        studio.page.animateTo(studio.page.value.roundToInt().coerceIn(0, lastColumn).toFloat())
                                        return@awaitEachGesture
                                    }
                                    val tap = down.position
                                    if (tap.y < cardsTopPx || tap.y > cardsBottomPx) return@awaitEachGesture
                                    val position = studio.page.value
                                    val tappedCol = (position + (tap.x - w / 2f) / resting.stride).roundToInt()
                                    if (tappedCol !in 0..lastColumn) return@awaitEachGesture
                                    val onCard = abs(tap.x - resting.centerX(tappedCol, position)) < resting.cardW / 2f &&
                                        abs(tap.y - resting.centerY) < resting.cardH / 2f
                                    if (!onCard) return@awaitEachGesture
                                    if (tappedCol != focused) {
                                        studio.page.animateTo(tappedCol.toFloat())
                                    } else {
                                        currentOnSet(tappedCol, 0f)
                                    }
                                }
                                1 -> {
                                    val flick = (-velocity.x / resting.stride).coerceIn(-3f, 3f)
                                    val target = (studio.page.value + flick * 0.3f).roundToInt().coerceIn(0, lastColumn)
                                    studio.page.animateTo(target.toFloat(), velocity = flick)
                                }
                                2 -> if (studio.selector.value < 0.999f) {
                                    val sinkVelocity = -velocity.y / sinkRange
                                    val pulled = (1f - studio.selector.value) * sinkRange
                                    if (pulled > 120.dp.toPx() || velocity.y > 1_400f) {
                                        currentOnSet(column, sinkVelocity)
                                    } else {
                                        studio.selector.animateTo(1f, velocity = sinkVelocity)
                                        if (abs(studio.page.value - column) > 0.0005f) {
                                            studio.page.animateTo(column.toFloat())
                                        }
                                    }
                                }
                            }
                        }
                    },
                ),
        ) {
            // Render non-live style cards (plus live card briefly during handoff)
            styles.forEachIndexed { index, style ->
                val isLive = index == studio.livePage
                val mountCard by remember(studio, index) {
                    derivedStateOf {
                        !isLive || studio.handoff.value > 0.001f
                    }
                }
                if (mountCard) {
                    key(style) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val g = geometry()
                                    val position = studio.page.value
                                    val live = index == studio.livePage
                                    val visible = g.visible(index, position) &&
                                        (!live || studio.handoff.value > 0.001f)
                                    if (!visible) {
                                        alpha = 0f
                                        return@graphicsLayer
                                    }
                                    alpha = if (live) studio.handoff.value.coerceIn(0f, 1f) else 1f
                                    scaleX = g.scale
                                    scaleY = g.scale
                                    translationX = g.centerX(index, position) - w / 2f
                                    translationY = g.centerY - h / 2f
                                    shape = cachedCornerShape(
                                        CardCorner.toPx() * g.e.coerceIn(0f, 1f) / g.scale.coerceAtLeast(0.01f),
                                    )
                                    clip = true
                                }
                                .background(Color.Black)
                                .inert(),
                        ) {
                            previewContent(style)
                        }
                    }
                }
            }

            // Hairline border around every card (live card included)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val g = geometry()
                if (g.e < 0.02f) return@Canvas
                val e = g.e.coerceIn(0f, 1f)
                val stroke = 1.dp.toPx()
                val radius = CardCorner.toPx() * e
                val position = studio.page.value
                styles.indices.forEach { index ->
                    if (!g.visible(index, position)) return@forEach
                    val cx = g.centerX(index, position)
                    val cy = g.centerY
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f * e),
                        topLeft = Offset(cx - g.cardW / 2f + stroke / 2f, cy - g.cardH / 2f + stroke / 2f),
                        size = Size(g.cardW - stroke, g.cardH - stroke),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(stroke),
                    )
                }
            }

            // Dark scrim beneath cards so pagination dots & Edit/Set always read crisply
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val from = restingBottomPx + 2.dp.toPx()
                        val scrim = Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.9f),
                            startY = from,
                            endY = from + 64.dp.toPx(),
                        )
                        onDrawBehind {
                            val e = studio.selector.value.coerceIn(0f, 1f)
                            if (e > 0.01f) drawRect(scrim, topLeft = Offset(0f, from), alpha = e)
                        }
                    },
            )

            // Header: "<" circle button + "Styles" + sliding focused theme name
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop + 10.dp, start = 22.dp, end = 22.dp)
                    .height(40.dp)
                    .graphicsLayer {
                        val e = studio.selector.value.coerceIn(0f, 1f)
                        translationY = -(1f - e) * (statusTop.toPx() + 70.dp.toPx())
                        alpha = e
                    },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(enabled = interactiveReady) { studio.back() },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Styles",
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    AnimatedContent(
                        targetState = styles.getOrNull(focused)?.studioDisplayName().orEmpty(),
                        transitionSpec = {
                            (slideInVertically(tween(320)) { it } + fadeIn(tween(240))) togetherWith
                                (slideOutVertically(tween(280)) { -it } + fadeOut(tween(180)))
                        },
                        label = "selectorStyleName",
                    ) { name ->
                        Text(
                            text = name,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // Under the cards: pagination dots + Edit / Set pill buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints.copy(minHeight = 0))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            p.placeWithLayer(0, (restingBottomPx + 18.dp.toPx()).roundToInt()) {
                                val e = studio.selector.value.coerceIn(0f, 1f)
                                translationY = (1f - e) * 160.dp.toPx()
                                alpha = e
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.size(width = (columnCount * 11).dp, height = 5.dp)) {
                    val dot = 5.dp.toPx()
                    val step = 11.dp.toPx()
                    val position = studio.page.value.coerceIn(0f, lastColumn.toFloat())
                    val start = (size.width - (columnCount - 1) * step - dot) / 2f
                    repeat(columnCount) { i ->
                        val near = (1f - abs(position - i)).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.32f + 0.68f * near),
                            radius = dot / 2f,
                            center = Offset(start + i * step + dot / 2f, size.height / 2f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .then(if (w > h) Modifier.widthIn(max = 440.dp) else Modifier)
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioPillButton(
                        label = "Edit",
                        enabled = interactiveReady,
                        onClick = { onEdit(focused) },
                        modifier = Modifier.weight(1f),
                    )
                    StudioPillButton(
                        label = "Set",
                        enabled = interactiveReady,
                        onClick = { currentOnSet(focused, 0f) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.15f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
