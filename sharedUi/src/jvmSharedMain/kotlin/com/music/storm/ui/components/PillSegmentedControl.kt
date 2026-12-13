package com.music.storm.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.ui.graphics.fadingEdges
import com.music.storm.ui.player.PlayerSettings
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Apple's segmented control: a squircle track in the tertiary fill, and the
 * selected segment a squircle pill that slides between the others.
 *
 * The proportions are the Liquid Glass mode picker's, but both shapes are flat
 * fills — no backdrop is sampled — so it looks and costs the same whether
 * Liquid Glass is on or off.
 *
 * Every "pick one of these" in the app — Settings' choices, a folder's
 * Songs / Albums / Artists tabs, Search's sources and its YouTube filters.
 *
 * Segments share the track evenly while every label fits its share, take what
 * their labels need and split what is left while the labels fit together, and
 * past that keep their own widths and scroll, faded out at whichever edge has
 * more beyond it. The selection is kept in view.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Segments shown but not offered: their labels dimmed, taps ignored. */
    disabled: Set<Int> = emptySet(),
    /** Enables an interactive Liquid Glass sliding lens pill (drag + tap). */
    liquidGlassSlider: Boolean = false,
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val trackColor = if (liquidGlassSlider) {
        if (light) Color(0xFFE9EBF0).copy(alpha = 0.72f) else Color(0xFF24242A).copy(alpha = 0.76f)
    } else {
        TRACK_FILL.copy(alpha = if (light) LIGHT_TRACK_ALPHA else DARK_TRACK_ALPHA)
    }
    val pillColor = if (light) Color.White else DARK_PILL
    val labelColor = if (light) Color.Black else Color.White
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val selected = selectedIndex.takeIf { it in options.indices }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(trackColor)
            .then(
                if (liquidGlassSlider) {
                    Modifier.border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            if (light) {
                                listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.08f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
                            },
                        ),
                        shape = TrackShape,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        val inset = with(density) { TRACK_PADDING.toPx() }
        val labelPadding = with(density) { LABEL_PADDING.toPx() }
        val viewport = constraints.maxWidth.toFloat()
        val room = viewport - inset * 2f
        val natural = remember(options, style, measurer, density) {
            options.map { label ->
                measurer.measure(label, style, maxLines = 1, softWrap = false).size.width + labelPadding * 2f
            }
        }
        val needed = natural.sum()
        val scrolls = needed > room
        val widths = when {
            scrolls -> natural
            natural.max() * options.size <= room -> List(options.size) { room / options.size }
            else -> natural.map { it + (room - needed) / options.size }
        }
        val starts = widths.runningFold(inset) { start, width -> start + width }
        val contentWidth = if (scrolls) needed + inset * 2f else viewport

        var isDraggingPill by remember { mutableStateOf(false) }
        var dragPillCenter by remember { mutableFloatStateOf(0f) }
        val dragScale by animateFloatAsState(
            targetValue = if (isDraggingPill && liquidGlassSlider && !reduceAnimation) 1.06f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
            label = "glassSliderLift",
        )

        val motion: AnimationSpec<Float> = if (reduceAnimation) snap() else spring(
            if (liquidGlassSlider) 0.72f else PILL_DAMPING,
            if (liquidGlassSlider) Spring.StiffnessMedium else Spring.StiffnessMediumLow,
        )
        val targetStart = selected?.let(starts::get) ?: 0f
        val targetWidth = selected?.let(widths::get) ?: 0f
        val animPillStart by animateFloatAsState(targetStart, motion, label = "segmentStart")
        val pillWidth by animateFloatAsState(targetWidth, motion, label = "segmentWidth")
        val pillStart = if (isDraggingPill && liquidGlassSlider) {
            (dragPillCenter - pillWidth / 2f).coerceIn(inset, (contentWidth - inset - pillWidth).coerceAtLeast(inset))
        } else {
            animPillStart
        }

        val currentSelected by rememberUpdatedState(selected)
        val currentOnSelect by rememberUpdatedState(onSelect)
        val currentStarts by rememberUpdatedState(starts)
        val currentWidths by rememberUpdatedState(widths)

        val scroll = rememberScrollState()
        // The selection centred, as far as the ends allow: there at once the
        // first time, slid there after.
        val placed = remember { booleanArrayOf(false) }
        LaunchedEffect(selected, natural, viewport) {
            if (!scrolls || selected == null) return@LaunchedEffect
            val max = snapshotFlow { scroll.maxValue }.first { it > 0 }
            val centred = (starts[selected] + widths[selected] / 2f - viewport / 2f).roundToInt().coerceIn(0, max)
            if (placed[0] && !reduceAnimation) scroll.animateScrollTo(centred) else scroll.scrollTo(centred)
            placed[0] = true
        }

        Box(
            Modifier
                .fillMaxWidth()
                .then(
                    if (scrolls) {
                        // Out at whichever edge has more beyond it, deepening as
                        // that edge's overflow grows to a fade's width.
                        val fadePx = with(density) { EDGE_FADE.toPx() }
                        Modifier
                            .fadingEdges(
                                EDGE_FADE,
                                start = { scroll.value / fadePx },
                                end = { (scroll.maxValue - scroll.value) / fadePx },
                            )
                            .horizontalScroll(scroll)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                Modifier
                    .width(with(density) { contentWidth.toDp() })
                    .padding(vertical = TRACK_PADDING)
                    .then(
                        if (liquidGlassSlider && enabled && !scrolls) {
                            Modifier.pointerInput(options.size, disabled) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var activeDrag = false
                                    var totalDx = 0f
                                    var lastIdx = currentSelected ?: -1
                                    horizontalDrag(down.id) { change ->
                                        val dx = change.positionChange().x
                                        totalDx += abs(dx)
                                        if (totalDx > 6f) {
                                            if (!activeDrag) {
                                                activeDrag = true
                                                isDraggingPill = true
                                            }
                                            change.consume()
                                            val x = change.position.x
                                            dragPillCenter = x
                                            val hit = currentWidths.indices.firstOrNull { i ->
                                                x >= currentStarts[i] && x <= currentStarts[i] + currentWidths[i]
                                            }
                                            if (hit != null && hit != lastIdx && hit !in disabled) {
                                                lastIdx = hit
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                currentOnSelect(hit)
                                            }
                                        }
                                    }
                                    isDraggingPill = false
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (selected != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            // Read here rather than in composition, so the slide
                            // relays this box out and recomposes nothing.
                            .layout { measurable, constraints ->
                                val width = pillWidth.roundToInt().coerceAtLeast(0)
                                val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                                layout(constraints.maxWidth, constraints.maxHeight) {
                                    placeable.place(pillStart.roundToInt(), 0)
                                }
                            }
                            .graphicsLayer {
                                if (liquidGlassSlider) {
                                    scaleX = dragScale
                                    scaleY = dragScale
                                }
                            }
                            .then(
                                if (liquidGlassSlider) {
                                    Modifier
                                        .clip(PillShape)
                                        .background(
                                            Brush.verticalGradient(
                                                if (light) {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.94f),
                                                        Color(0xFFF6F7FB).copy(alpha = 0.78f),
                                                        Color.White.copy(alpha = 0.88f),
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.24f),
                                                        Color.White.copy(alpha = 0.13f),
                                                        Color.White.copy(alpha = 0.18f),
                                                    )
                                                },
                                            ),
                                        )
                                        .drawBehind {
                                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                                            // Specular top-left -> bottom-right liquid glass rim
                                            drawRoundRect(
                                                brush = Brush.linearGradient(
                                                    colors = if (light) {
                                                        listOf(
                                                            Color.White.copy(alpha = 0.98f),
                                                            Color.White.copy(alpha = 0.25f),
                                                            Color.Black.copy(alpha = 0.10f),
                                                            Color.White.copy(alpha = 0.75f),
                                                        )
                                                    } else {
                                                        listOf(
                                                            Color.White.copy(alpha = 0.52f),
                                                            Color.White.copy(alpha = 0.12f),
                                                            Color.Black.copy(alpha = 0.22f),
                                                            Color.White.copy(alpha = 0.36f),
                                                        )
                                                    },
                                                    start = Offset.Zero,
                                                    end = Offset(size.width, size.height),
                                                ),
                                                cornerRadius = r,
                                                style = Stroke(width = 1.15.dp.toPx()),
                                            )
                                        }
                                } else {
                                    Modifier
                                        .clip(PillShape)
                                        .background(pillColor)
                                },
                            ),
                    )
                }
                options.forEachIndexed { index, label ->
                    Box(
                        modifier = Modifier
                            .atX(starts[index])
                            .width(with(density) { widths[index].toDp() })
                            .clickable(
                                enabled = enabled && index !in disabled,
                                interactionSource = null,
                                indication = null,
                            ) {
                                if (index != selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(vertical = LABEL_VERTICAL_PADDING),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = if (liquidGlassSlider && index == selected) {
                                style.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                style
                            },
                            color = if (index in disabled) labelColor.copy(alpha = DISABLED_LABEL_ALPHA) else labelColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/** Placed [x] pixels along. */
private fun Modifier.atX(x: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { placeable.place(IntOffset(x.roundToInt(), 0)) }
}

private val TrackShape = SquirclePillShape()
private val PillShape = SquirclePillShape()

/** Apple's tertiary fill: a grey at a quarter on dark and an eighth on light. */
private val TRACK_FILL = Color(0xFF767680)
private const val DARK_TRACK_ALPHA = 0.24f
private const val LIGHT_TRACK_ALPHA = 0.12f

/** The selected segment on dark, Apple's lifted grey; on light it is white. */
private val DARK_PILL = Color(0xFF636366)

private val TRACK_PADDING = 4.dp
/** Air either side of a label: past this a segment reads as a word, not a cramped tab. */
private val LABEL_PADDING = 18.dp
private val LABEL_VERTICAL_PADDING = 9.dp
private val EDGE_FADE = 28.dp
private const val PILL_DAMPING = 0.8f
private const val DISABLED_LABEL_ALPHA = 0.3f
