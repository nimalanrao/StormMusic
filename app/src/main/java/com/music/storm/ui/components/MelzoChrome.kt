package com.music.storm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.R
import com.music.storm.data.model.Song
import com.music.storm.data.settings.AppSettings
import com.music.storm.playback.PlaybackPosition
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.player.PlayerDock
import com.music.storm.ui.player.morph.PlayerMorph
import com.music.storm.ui.player.morph.miniArtworkMorphSource
import com.music.storm.ui.player.morph.miniContainerMorphSource
import com.music.storm.ui.theme.MelzoAccent
import com.music.storm.ui.theme.MelzoCardSurface
import com.music.storm.ui.theme.MelzoMuted
import com.music.storm.ui.theme.rememberArtworkPalette

/**
 * 1:1 Melzo Spotify Redesign bottom chrome:
 * - 4-stop vertical black scrim fade (`0% -> 70% -> 92% -> 100%`)
 * - 54dp artwork-tinted MiniPlayer (`8dp` radius, `40dp` `4dp`-rounded cover, `400ms` cover-tint fade,
 *   `220ms` song crossfade, spring `0.96x` press, `GlyphSwap` Play/Pause, thin 2dp bottom progress bar)
 * - 58dp Spotify Bottom Navigation strip (`26dp` icon + `11sp` label, `#FFFFFF` selected / `#B3B3B3` muted,
 *   tactile spring bounce on tap)
 */
@Composable
fun MelzoBottomChrome(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    animationsActive: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    dock: PlayerDock? = null,
    pull: MiniPlayerPull? = null,
    modifier: Modifier = Modifier,
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)? = null,
) {
    val navScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.30f to Color.Black.copy(alpha = 0.70f),
            0.60f to Color.Black.copy(alpha = 0.92f),
            1.0f to Color.Black,
        )
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(navScrim)
            .navigationBarsPadding(),
    ) {
        if (song != null) {
            MelzoMiniPlayer(
                song = song,
                isPlaying = isPlaying,
                isLoading = isLoading,
                position = position,
                durationMs = durationMs,
                animationsActive = animationsActive,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onExpand = onExpand,
                controlsLocked = controlsLocked,
                onBlockedControl = onBlockedControl,
                dock = dock,
                pull = pull,
                autoMixArtwork = autoMixArtwork,
            )
            Spacer(Modifier.height(4.dp))
        }
        MelzoBottomNavigation(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onTabSelected = onTabSelected,
            onActiveTabTap = onActiveTabTap,
        )
    }
}

@Composable
private fun MelzoMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    animationsActive: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)?,
) {
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val palette = rememberArtworkPalette(song.thumbnailUrl)
    val dominantTint = palette?.wash ?: palette?.background ?: MelzoCardSurface
    val targetTint = remember(dominantTint) {
        if (dominantTint == Color.Transparent) {
            MelzoCardSurface
        } else {
            lerp(dominantTint, Color(0xFF181818), 0.35f).copy(alpha = 1f)
        }
    }
    val cardColor by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = if (reduceAnimation) 0 else 400, easing = FastOutSlowInEasing),
        label = "melzoMiniTint",
    )

    val pressSource = remember { MutableInteractionSource() }
    val pressed by pressSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceAnimation) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "melzoMiniPress",
    )

    val safeDurationMs = durationMs.coerceAtLeast(1L)
    val fraction = (position.positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)

    val cardShape = remember { RoundedCornerShape(8.dp) }
    val artShape = remember { RoundedCornerShape(4.dp) }
    val artCornerPx = with(LocalDensity.current) { 4.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (PlayerMorph.active || PlayerMorph.landingActive) 0f else 1f
            }
            .miniPlayerGestures(
                pull = pull,
                onNext = {
                    haptics.play(Haptic.SkipNext)
                    onNext()
                },
                onPrevious = {
                    haptics.play(Haptic.SkipPrevious)
                    onPrevious()
                },
                locked = controlsLocked,
                onBlocked = onBlockedControl,
            )
            .clip(cardShape)
            .background(cardColor)
            .miniContainerMorphSource()
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onExpand,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(start = 8.dp, end = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .playerDockArt(dock, 4.dp)
                    .miniArtworkMorphSource(artCornerPx)
                    .clip(artShape)
                    .background(Color(0xFF2A2A2A)),
            ) {
                MiniPlayerArtwork(song, autoMixArtwork)
            }

            Spacer(Modifier.width(10.dp))

            AnimatedContent(
                targetState = song.videoId to (song.title to song.artist),
                transitionSpec = {
                    fadeIn(tween(if (reduceAnimation) 0 else 220)) togetherWith
                        fadeOut(tween(if (reduceAnimation) 0 else 160))
                },
                modifier = Modifier.weight(1f),
                label = "melzoMiniText",
            ) { (_, meta) ->
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = meta.first,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.then(
                            if (animationsActive && isPlaying) {
                                Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 34.dp, initialDelayMillis = 2000)
                            } else Modifier,
                        ),
                    )
                    if (meta.second.isNotBlank()) {
                        Text(
                            text = meta.second,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    if (controlsLocked) onBlockedControl() else {
                        haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                        onPlayPause()
                    }
                },
                modifier = Modifier.size(38.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                } else {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            if (reduceAnimation) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                (scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), initialScale = 0.6f) + fadeIn(tween(120))) togetherWith
                                    (scaleOut(tween(90), targetScale = 0.6f) + fadeOut(tween(90)))
                            }
                        },
                        label = "melzoGlyphSwap",
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(if (playing) 24.dp else 28.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    if (controlsLocked) onBlockedControl() else {
                        haptics.play(Haptic.SkipNext)
                        onNext()
                    }
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.play_next),
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Melzo hairline 2dp progress track at the bottom of the mini player card
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(Color.White),
            )
        }
    }
}

@Composable
private fun MelzoBottomNavigation(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
) {
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val pressSource = remember { MutableInteractionSource() }
            val pressed by pressSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = when {
                    reduceAnimation -> 1f
                    pressed -> 0.90f
                    selected -> 1.04f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "melzoTabScale_$index",
            )
            val tint by animateColorAsState(
                targetValue = if (selected) Color.White else MelzoMuted,
                animationSpec = tween(if (reduceAnimation) 0 else 150),
                label = "melzoTabTint_$index",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clickable(
                        interactionSource = pressSource,
                        indication = null,
                        onClick = {
                            if (selected) {
                                onActiveTabTap()
                            } else {
                                haptics.play(Haptic.Select)
                                onTabSelected(index)
                            }
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) MelzoAccent else tint,
                    modifier = Modifier.size(25.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
