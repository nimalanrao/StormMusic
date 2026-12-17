package com.music.storm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.R
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

const val DEFAULT_HOLD_DURATION_MS = 1650L

/**
 * Shared press-and-hold interaction driver used across every destructive / reset / delete
 * action in Storm. Animates [progress] smoothly from 0f..1f over [durationMs], emits tactile
 * ticks along the way, fires [onConfirmed] at 100%, and springs cleanly back if released early.
 */
@Composable
private fun rememberHoldState(
    enabled: Boolean,
    durationMs: Long,
    onConfirmed: () -> Unit,
): HoldController {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnConfirmed by rememberUpdatedState(onConfirmed)
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    var showTapHint by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(showTapHint) {
        if (showTapHint) {
            delay(1350L)
            showTapHint = false
        }
    }

    return remember(scope, durationMs) {
        HoldController(
            progress = progress,
            shake = shake,
            isHoldingProvider = { holding },
            showTapHintProvider = { showTapHint },
            modifier = Modifier.pointerInput(durationMs) {
                val slopMarginPx = 32.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture
                    down.consume()
                    holding = true
                    showTapHint = false
                    var completed = false
                    var lastBucket = 0
                    haptics.play(Haptic.Tick)
                    val job = scope.launch {
                        try {
                            progress.snapTo(0f)
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = durationMs.toInt(),
                                    easing = LinearEasing,
                                ),
                            ) {
                                val bucket = (value * 4f).toInt().coerceIn(0, 4)
                                if (bucket > lastBucket && bucket < 4) {
                                    lastBucket = bucket
                                    haptics.play(Haptic.Tick)
                                }
                            }
                            completed = true
                            haptics.play(Haptic.Slam)
                            currentOnConfirmed()
                        } catch (_: CancellationException) {
                            // Released early
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val p = change.position
                            val outside = p.x < -slopMarginPx || p.y < -slopMarginPx ||
                                p.x > size.width + slopMarginPx || p.y > size.height + slopMarginPx
                            if (outside) break
                            change.consume()
                        }
                    } finally {
                        holding = false
                        if (!completed) {
                            val tappedBriefly = progress.value < 0.25f
                            job.cancel()
                            scope.launch {
                                progress.animateTo(
                                    0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                )
                            }
                            if (tappedBriefly) {
                                showTapHint = true
                                haptics.play(Haptic.Tap)
                                scope.launch {
                                    shake.snapTo(0f)
                                    shake.animateTo(-6f, tween(45))
                                    shake.animateTo(6f, tween(65))
                                    shake.animateTo(-3f, tween(55))
                                    shake.animateTo(0f, tween(55))
                                }
                            }
                        } else {
                            scope.launch {
                                delay(140L)
                                progress.snapTo(0f)
                            }
                        }
                    }
                }
            },
        )
    }
}

private class HoldController(
    val progress: Animatable<Float, *>,
    val shake: Animatable<Float, *>,
    private val isHoldingProvider: () -> Boolean,
    private val showTapHintProvider: () -> Boolean,
    val modifier: Modifier,
) {
    val isHolding: Boolean get() = isHoldingProvider()
    val showTapHint: Boolean get() = showTapHintProvider()
}

/**
 * Liquid Glass pill/capsule Hold-to-Delete or Hold-to-Reset button with a smooth sweeping fill
 * animation, live remaining countdown hint, subtle scale pulse, and haptic confirmation.
 */
@Composable
fun HoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdLabel: String = "Keep holding…",
    tapHintLabel: String = "Hold to confirm",
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fillColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = fillColor,
    shape: Shape = Capsule(),
    height: Dp = 48.dp,
    holdDurationMs: Long = DEFAULT_HOLD_DURATION_MS,
) {
    val controller = rememberHoldState(enabled, holdDurationMs, onConfirmed)
    val frac = controller.progress.value.coerceIn(0f, 1f)
    val holding = controller.isHolding
    val scale by animateFloatAsState(
        targetValue = if (holding) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "holdBtnScale",
    )
    val secondsLeft = ceil(((1f - frac) * holdDurationMs) / 1000.0).toInt().coerceAtLeast(1)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = controller.shake.value
            }
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(fillColor.copy(alpha = 0.14f))
            .border(
                width = 0.85.dp,
                color = fillColor.copy(alpha = if (holding) 0.65f else 0.30f),
                shape = shape,
            )
            .then(controller.modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Sweeping Liquid Glass progress fill
        if (frac > 0.001f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                fillColor.copy(alpha = 0.82f),
                                fillColor,
                            ),
                        ),
                    ),
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (frac > 0.45f) Color.White else contentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            val displayText = when {
                holding -> "$holdLabel (${secondsLeft}s)"
                controller.showTapHint -> tapHintLabel
                else -> label
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                ),
                color = if (frac > 0.45f) Color.White else contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Full-width Hold-to-Confirm row used by [DestructiveRow], [AlertAction] when destructive/reset,
 * and menu destructive confirmation rows.
 */
@Composable
fun HoldToConfirmRow(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.error,
    centered: Boolean = true,
    minHeight: Dp = 48.dp,
    holdDurationMs: Long = DEFAULT_HOLD_DURATION_MS,
) {
    val controller = rememberHoldState(enabled, holdDurationMs, onConfirmed)
    val frac = controller.progress.value.coerceIn(0f, 1f)
    val holding = controller.isHolding
    val secondsLeft = ceil(((1f - frac) * holdDurationMs) / 1000.0).toInt().coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(minHeight)
            .graphicsLayer { translationX = controller.shake.value }
            .alpha(if (enabled) 1f else 0.38f)
            .then(controller.modifier),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
    ) {
        // Animated horizontal sweep across the row
        if (frac > 0.001f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                tint.copy(alpha = 0.24f),
                                tint.copy(alpha = 0.46f),
                            ),
                        ),
                    ),
            )
        }
        // Bottom glowing progress bar hairline
        if (frac > 0.001f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(frac)
                    .height(2.5.dp)
                    .background(tint),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            AnimatedContent(
                targetState = when {
                    holding -> "Keep holding… ${secondsLeft}s"
                    controller.showTapHint -> "Hold $label"
                    else -> label
                },
                transitionSpec = { fadeIn(tween(110)) togetherWith fadeOut(tween(90)) },
                label = "holdRowLabel",
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (holding) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
        }
    }
}

/**
 * Circular Hold-to-Delete icon button (e.g. per-row delete in Cached Lyrics) that draws a smooth
 * sweeping crimson ring and inner liquid fill as the user holds for ~1.5 seconds.
 */
@Composable
fun HoldToConfirmIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.error,
    idleTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 40.dp,
    holdDurationMs: Long = 1450L,
) {
    val controller = rememberHoldState(enabled, holdDurationMs, onConfirmed)
    val frac = controller.progress.value.coerceIn(0f, 1f)
    val holding = controller.isHolding
    val scale by animateFloatAsState(
        targetValue = if (holding) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "holdIconScale",
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = controller.shake.value
            }
            .clip(CircleShape)
            .background(
                when {
                    holding -> tint.copy(alpha = 0.14f + 0.34f * frac)
                    controller.showTapHint -> tint.copy(alpha = 0.16f)
                    else -> Color.Transparent
                },
            )
            .then(controller.modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (frac > 0.001f || controller.showTapHint) {
            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = tint.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                if (frac > 0.001f) {
                    drawArc(
                        color = tint,
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        style = stroke,
                    )
                }
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (holding || controller.showTapHint) tint else idleTint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Liquid Glass [GlasmioBottomSheet] confirmation prompt with a multi-second [HoldToConfirmButton],
 * used for Storage cache clearing, model deletion, and Settings resets.
 */
@Composable
fun HoldToConfirmSheet(
    title: String,
    description: String,
    holdActionLabel: String,
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    holdDurationMs: Long = DEFAULT_HOLD_DURATION_MS,
) {
    val glassColors = LocalGlassColors.current
    val backdrop = LocalBlurBackdrop.current
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        backdrop = backdrop,
        visible = true,
        fitContent = true,
        title = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Text(
                text = title,
                style = IosTypography.title3,
                fontWeight = FontWeight.Bold,
                color = glassColors.content,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = glassColors.secondaryContent,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            HoldToConfirmButton(
                label = holdActionLabel,
                holdLabel = "Holding…",
                tapHintLabel = "Press & hold to confirm",
                icon = icon,
                onConfirmed = {
                    onConfirmed()
                    onDismiss()
                },
                height = 52.dp,
                shape = ContinuousRoundedRectangle(26.dp),
                holdDurationMs = holdDurationMs,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(ContinuousRoundedRectangle(23.dp))
                    .background(glassColors.content.copy(alpha = 0.08f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = glassColors.content,
                )
            }
        }
    }
}

/** Heuristic for automatically protecting delete/clear/reset/remove confirmation labels. */
internal fun isDestructiveOrResetLabel(label: String): Boolean {
    val lower = label.lowercase()
    return lower.contains("delete") ||
        lower.contains("clear") ||
        lower.contains("reset") ||
        lower.contains("remove") ||
        lower.contains("replace") ||
        lower.contains("sign out") ||
        lower.contains("disconnect") ||
        lower.contains("wipe")
}
