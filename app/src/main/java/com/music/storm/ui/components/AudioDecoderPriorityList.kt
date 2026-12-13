package com.music.storm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.storm.R
import com.music.storm.playback.AudioDecoders
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import java.util.Locale

@Composable
internal fun DecoderFormatHeader(label: String) {
    Text(
        text = label.uppercase(Locale.ROOT),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun AudioDecoderLabel(entry: AudioDecoders.Entry): String = when (entry.kind) {
    AudioDecoders.Kind.INPROC -> stringResource(R.string.decoder_role_inprocess)
    AudioDecoders.Kind.PLATFORM -> stringResource(R.string.decoder_role_platform)
    AudioDecoders.Kind.GOOGLE -> stringResource(R.string.decoder_role_google)
    AudioDecoders.Kind.SAMSUNG -> stringResource(R.string.decoder_role_samsung)
    AudioDecoders.Kind.UNKNOWN -> entry.name
}

@Composable
private fun AudioDecoderDetail(format: AudioDecoders.Format, entry: AudioDecoders.Entry): String? = when (entry.kind) {
    AudioDecoders.Kind.INPROC -> format.inprocDetail?.let { stringResource(it) }
    AudioDecoders.Kind.PLATFORM -> stringResource(R.string.flac_decoder_platform_detail)
    AudioDecoders.Kind.GOOGLE -> stringResource(R.string.flac_decoder_google_detail)
    AudioDecoders.Kind.SAMSUNG -> stringResource(R.string.flac_decoder_samsung_detail)
    AudioDecoders.Kind.UNKNOWN -> null
}

@Composable
internal fun ReorderableDecoderList(
    format: AudioDecoders.Format,
    entries: List<AudioDecoders.Entry>,
    enabled: Set<String>,
    onReorder: (List<AudioDecoders.Entry>) -> Unit,
    onToggle: (AudioDecoders.Entry) -> Unit,
) {
    val haptics = rememberHaptics()
    var liveOrder by remember(entries) { mutableStateOf(entries) }
    var draggedName by remember { mutableStateOf<String?>(null) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var startIndex by remember { mutableIntStateOf(0) }
    var pitchPx by remember { mutableFloatStateOf(0f) }
    var lockedPitchPx by remember { mutableFloatStateOf(0f) }
    val reorderable = entries.size > 1

    fun advanceDrag(delta: Float) {
        val name = draggedName ?: return
        val pitch = lockedPitchPx
        if (pitch <= 0f) return
        var index = liveOrder.indexOfFirst { it.name == name }
        if (index < 0) return
        totalDrag = (totalDrag + delta).coerceIn(
            -startIndex * pitch,
            (liveOrder.lastIndex - startIndex) * pitch,
        )
        while (true) {
            val travelled = totalDrag / pitch
            val moved = (index - startIndex).toFloat()
            if (travelled > moved + DECODER_SWAP_THRESHOLD && index < liveOrder.lastIndex) {
                liveOrder = liveOrder.toMutableList().apply { add(index + 1, removeAt(index)) }
                index++
                haptics.play(Haptic.Tick)
            } else if (travelled < moved - DECODER_SWAP_THRESHOLD && index > 0) {
                liveOrder = liveOrder.toMutableList().apply { add(index - 1, removeAt(index)) }
                index--
                haptics.play(Haptic.Tick)
            } else {
                break
            }
        }
    }

    Column {
        liveOrder.forEachIndexed { slotIndex, entry ->
            key(entry.name) {
                val checked = entry.name in enabled
                val toggleable = !checked || enabled.size > 1
                val dragging = entry.name == draggedName

                // Smoothly animate sibling rows into their new slot when swapped.
                var previousSlot by remember { mutableIntStateOf(slotIndex) }
                val siblingOffset = remember { Animatable(0f) }
                LaunchedEffect(slotIndex) {
                    val deltaSlots = previousSlot - slotIndex
                    previousSlot = slotIndex
                    if (!dragging && deltaSlots != 0 && lockedPitchPx > 0f) {
                        siblingOffset.snapTo(deltaSlots * lockedPitchPx)
                        siblingOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                }

                val dragScale by animateFloatAsState(
                    targetValue = if (dragging) 1.025f else 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "decoderDragScale",
                )
                val rowBg by animateColorAsState(
                    targetValue = if (dragging) {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
                    } else {
                        Color.Transparent
                    },
                    label = "decoderDragBg",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (dragging) 2f else 0f)
                        .onSizeChanged { pitchPx = it.height.toFloat() }
                        .graphicsLayer {
                            translationY = if (dragging) {
                                totalDrag - (slotIndex - startIndex) * lockedPitchPx
                            } else {
                                siblingOffset.value
                            }
                            scaleX = dragScale
                            scaleY = dragScale
                            shadowElevation = if (dragging) 14.dp.toPx() else 0f
                            shape = RoundedCornerShape(14.dp)
                            clip = dragging
                        }
                        .background(rowBg),
                ) {
                    if (slotIndex > 0) AlertRule()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clickable(
                                enabled = toggleable,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = { onToggle(entry) },
                            )
                            .padding(start = 10.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (reorderable) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggedName = entry.name
                                                totalDrag = 0f
                                                startIndex = liveOrder.indexOf(entry)
                                                lockedPitchPx = pitchPx
                                                haptics.play(Haptic.Tap)
                                            },
                                            onDrag = { change, delta ->
                                                change.consume()
                                                advanceDrag(delta.y)
                                            },
                                            onDragEnd = {
                                                draggedName = null
                                                totalDrag = 0f
                                                onReorder(liveOrder)
                                            },
                                            onDragCancel = {
                                                draggedName = null
                                                totalDrag = 0f
                                                liveOrder = entries
                                            },
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = stringResource(R.string.drag_to_reorder),
                                    tint = if (dragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        } else {
                            Spacer(Modifier.width(6.dp))
                        }

                        // Priority badge
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (checked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${slotIndex + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = if (checked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                },
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = AudioDecoderLabel(entry),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                                    .copy(alpha = if (checked) 1f else 0.52f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AudioDecoderDetail(format, entry)?.let { detail ->
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        IosSwitch(
                            checked = checked,
                            onCheckedChange = { if (toggleable) onToggle(entry) },
                            enabled = toggleable,
                        )
                    }
                }
            }
        }
    }
}

private const val DECODER_SWAP_THRESHOLD = 0.56f
