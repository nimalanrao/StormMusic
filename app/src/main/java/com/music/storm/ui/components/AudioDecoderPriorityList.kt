package com.music.storm.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.util.Locale

@Composable
internal fun DecoderFormatHeader(label: String) {
    Text(
        text = label.uppercase(Locale.ROOT),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.W600,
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
            } else if (travelled < moved - DECODER_SWAP_THRESHOLD && index > 0) {
                liveOrder = liveOrder.toMutableList().apply { add(index - 1, removeAt(index)) }
                index--
            } else {
                break
            }
        }
    }

    Column {
        liveOrder.forEach { entry ->
            key(entry.name) {
                val checked = entry.name in enabled
                val toggleable = !checked || enabled.size > 1
                val dragging = entry.name == draggedName
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (dragging) 1f else 0f)
                        .onSizeChanged { pitchPx = it.height.toFloat() }
                        .graphicsLayer {
                            translationY = if (dragging) {
                                totalDrag - (liveOrder.indexOf(entry) - startIndex) * lockedPitchPx
                            } else {
                                0f
                            }
                        },
                ) {
                    AlertRule()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ACTION_HEIGHT)
                            .clickable(
                                enabled = toggleable,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = { onToggle(entry) },
                            )
                            .padding(start = 4.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (reorderable) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = stringResource(R.string.drag_to_reorder),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(18.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggedName = entry.name
                                                totalDrag = 0f
                                                startIndex = liveOrder.indexOf(entry)
                                                lockedPitchPx = pitchPx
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
                                    },
                            )
                        } else {
                            Spacer(Modifier.width(30.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = AudioDecoderLabel(entry),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                color = MaterialTheme.colorScheme.onSurface
                                    .copy(alpha = if (toggleable) 1f else 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AudioDecoderDetail(format, entry)?.let { detail ->
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 15.sp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.enabled),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DECODER_SWAP_THRESHOLD = 0.6f
