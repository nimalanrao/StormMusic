package com.music.storm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.R
import com.music.storm.data.lyrics.CachedLyricsSummary
import com.music.storm.data.lyrics.LyricsDiskCache
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Liquid Glass sheet for viewing and managing cached lyrics inside Settings -> Storage.
 * Features animated spring navigation between list and lyric reader, plus Hold-to-Delete
 * animations for both individual songs and clearing all cached lyrics.
 */
@Composable
fun CachedLyricsDialog(
    onDismiss: () -> Unit,
) {
    val entries by LyricsDiskCache.entries.collectAsStateWithLifecycle()
    val totalBytes by LyricsDiskCache.totalBytes.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val glassColors = LocalGlassColors.current
    val backdrop = LocalBlurBackdrop.current
    var selected by remember { mutableStateOf<CachedLyricsSummary?>(null) }
    var selectedText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { LyricsDiskCache.refreshIndex() }
    }
    LaunchedEffect(selected?.videoId) {
        val current = selected
        selectedText = if (current != null) {
            withContext(Dispatchers.IO) { LyricsDiskCache.readReadableText(current.videoId) }
        } else {
            null
        }
    }

    val cellBg = if (glassColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val cellBorder = if (glassColors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)
    val cardShape = remember { ContinuousRoundedRectangle(24.dp) }

    GlasmioBottomSheet(
        onDismissRequest = {
            if (selected != null) {
                haptics.play(Haptic.Tap)
                selected = null
            } else {
                onDismiss()
            }
        },
        skipPartiallyExpanded = true,
        backdrop = backdrop,
        visible = true,
        fitContent = true,
        title = stringResource(R.string.cached_lyrics),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 18.dp)
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val active = selected
                if (active != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cellBg)
                            .border(0.75.dp, cellBorder, CircleShape)
                            .clickable {
                                haptics.play(Haptic.Tap)
                                selected = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = glassColors.content,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active?.title ?: stringResource(R.string.cached_lyrics),
                        style = IosTypography.title3,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = if (active != null) {
                        buildString {
                            if (active.artist.isNotBlank()) {
                                append(active.artist)
                                append(" · ")
                            }
                            append(active.sourceLabel)
                            append(if (active.synced) " · Synced" else " · Plain")
                        }
                    } else {
                        stringResource(
                            R.string.cached_lyrics_count_size,
                            entries.size,
                            formatLyricsBytes(totalBytes),
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = glassColors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(cellBg)
                        .border(0.75.dp, cellBorder, CircleShape)
                        .clickable {
                            haptics.play(Haptic.Tap)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = glassColors.content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Animated list <-> reader body
            AnimatedContent(
                targetState = selected,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(spring(0.84f, 420f)) { it / 3 } +
                            fadeIn(tween(180)) +
                            scaleIn(spring(0.84f, 420f), initialScale = 0.96f)) togetherWith
                            (slideOutHorizontally(tween(160)) { -it / 5 } +
                                fadeOut(tween(130)) +
                                scaleOut(tween(150), targetScale = 0.96f))
                    } else {
                        (slideInHorizontally(spring(0.84f, 420f)) { -it / 4 } +
                            fadeIn(tween(180)) +
                            scaleIn(spring(0.84f, 420f), initialScale = 0.96f)) togetherWith
                            (slideOutHorizontally(tween(160)) { it / 3 } +
                                fadeOut(tween(130)) +
                                scaleOut(tween(150), targetScale = 0.96f))
                    }
                },
                label = "cachedLyricsNav",
            ) { active ->
                if (active != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(cardShape)
                                .background(cellBg)
                                .border(0.75.dp, cellBorder, cardShape),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                            ) {
                                Text(
                                    text = selectedText.orEmpty().ifBlank { stringResource(R.string.cached_lyrics_empty_text) },
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                    ),
                                    color = glassColors.content,
                                )
                            }
                        }
                        HoldToConfirmButton(
                            label = "Hold to Delete Lyrics",
                            holdLabel = "Deleting…",
                            tapHintLabel = "Press & hold to delete",
                            icon = Icons.Rounded.DeleteOutline,
                            onConfirmed = {
                                LyricsDiskCache.delete(active.videoId)
                                selected = null
                            },
                            height = 48.dp,
                            shape = ContinuousRoundedRectangle(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cellBg)
                            .border(0.75.dp, cellBorder, cardShape)
                            .padding(vertical = 44.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = glassColors.secondaryContent,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = stringResource(R.string.cached_lyrics_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = glassColors.secondaryContent,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(cardShape)
                                .background(cellBg)
                                .border(0.75.dp, cellBorder, cardShape),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(entries, key = { _, item -> item.videoId }) { index, entry ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        thickness = 0.5.dp,
                                        color = glassColors.separator,
                                    )
                                }
                                CachedLyricRow(
                                    entry = entry,
                                    contentColor = glassColors.content,
                                    secondaryColor = glassColors.secondaryContent,
                                    onSelect = {
                                        haptics.play(Haptic.Tap)
                                        selected = entry
                                    },
                                    onDeleteConfirmed = {
                                        LyricsDiskCache.delete(entry.videoId)
                                    },
                                    modifier = Modifier.animateItem(
                                        placementSpec = spring(dampingRatio = 0.84f, stiffness = 380f),
                                    ),
                                )
                            }
                        }

                        HoldToConfirmButton(
                            label = "Hold to Clear All Cached Lyrics",
                            holdLabel = "Clearing all…",
                            tapHintLabel = "Press & hold to clear all",
                            icon = Icons.Rounded.DeleteOutline,
                            onConfirmed = { LyricsDiskCache.clearAll() },
                            height = 48.dp,
                            shape = ContinuousRoundedRectangle(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CachedLyricRow(
    entry: CachedLyricsSummary,
    contentColor: Color,
    secondaryColor: Color,
    onSelect: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "cachedLyricRowScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSelect,
            )
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            val meta = buildString {
                if (entry.artist.isNotBlank()) {
                    append(entry.artist)
                    append(" · ")
                }
                append(entry.sourceLabel)
                append(" · ")
                append(if (entry.synced) "Synced" else "Plain")
                append(" · ")
                append(formatLyricsBytes(entry.sizeBytes))
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = secondaryColor.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
        HoldToConfirmIconButton(
            icon = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.delete),
            onConfirmed = onDeleteConfirmed,
            idleTint = secondaryColor,
            size = 38.dp,
        )
    }
}

internal fun formatLyricsBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
}
