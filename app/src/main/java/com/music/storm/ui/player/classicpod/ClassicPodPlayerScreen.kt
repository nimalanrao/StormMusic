package com.music.storm.ui.player.classicpod

import android.content.Context
import android.media.AudioManager
import android.os.BatteryManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.model.Song
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class PodScreen(val depth: Int, val title: String) {
    MAIN_MENU(0, "Storm"),
    PLAY_NEXT(1, "Play Next"),
    LYRICS(1, "Lyrics"),
    COVER_FLOW(1, "Cover Flow"),
    SHELL_COLOR(1, "Shell Color"),
    NOW_PLAYING(2, "Now Playing"),
}

private enum class NowPlayingBarMode {
    PROGRESS,
    SCRUB,
    VOLUME,
}

private enum class MainMenuItem(val label: String, val icon: ImageVector) {
    PLAY_NEXT("Play Next", Icons.Rounded.QueueMusic),
    LYRICS("Lyrics", Icons.Rounded.FormatQuote),
    NOW_PLAYING("Now Playing", Icons.Rounded.MusicNote),
    COVER_FLOW("Cover Flow", Icons.Rounded.Album),
    LIKE("Like Song", Icons.Rounded.Star),
    SHUFFLE("Shuffle", Icons.Rounded.Shuffle),
    REPEAT("Repeat", Icons.Rounded.Repeat),
    SHELL_COLOR("Shell Color", Icons.Rounded.Palette),
    EXIT("Close Player", Icons.Rounded.Close),
}

/**
 * Authentic ClassiPod (iPod Classic 6th/7th Gen) player screen for Storm.
 * Wired directly to Storm's live playback queue, controls, volume, and settings.
 */
@Composable
fun ClassicPodPlayerScreen(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    queue: List<Song>,
    queueIndex: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    isLiked: Boolean,
    lyrics: List<LyricLine>? = null,
    darkLcd: Boolean,
    shellColor: ClassicPodColor,
    customShellStyle: ClassicPodShellStyle? = null,
    clickSoundEnabled: Boolean,
    haptics: ClassicPodHaptics = ClassicPodHaptics.LIGHT,
    onShellColorChange: (ClassicPodColor) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val clickFeedback = rememberClickFeedback(clickSoundEnabled, haptics)

    var screen by remember { mutableStateOf(PodScreen.NOW_PLAYING) }
    var menuCursor by remember { mutableIntStateOf(0) }
    var queueCursor by remember(queueIndex) { mutableIntStateOf((queueIndex + 1).coerceAtLeast(0)) }
    var lyricsCursor by remember(song.videoId) { mutableIntStateOf(0) }
    var coverFlowIndex by remember(queueIndex) { mutableIntStateOf(queueIndex.coerceAtLeast(0)) }
    var colorCursor by remember(shellColor) { mutableIntStateOf(ClassicPodColor.entries.indexOf(shellColor)) }

    var barMode by remember { mutableStateOf(NowPlayingBarMode.PROGRESS) }
    var volumeFraction by remember { mutableFloatStateOf(readMediaVolumeFraction(audioManager)) }
    var lastVolumeTouchMs by remember { mutableLongStateOf(0L) }

    // Auto-return from Volume HUD to Progress bar after 2.4s of inactivity
    LaunchedEffect(barMode, lastVolumeTouchMs) {
        if (barMode == NowPlayingBarMode.VOLUME) {
            delay(2400L)
            barMode = NowPlayingBarMode.PROGRESS
        }
    }

    val batteryPercent = remember { readBatteryPercent(context) }
    val shell = customShellStyle ?: shellColor.style
    val effectiveQueue = remember(queue, song) {
        if (queue.isNotEmpty()) queue else listOf(song)
    }

    val frameModifier = if (shell.solidFrameColor != null) {
        Modifier.background(shell.solidFrameColor)
    } else {
        Modifier.background(Brush.verticalGradient(shell.frameGradient))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(frameModifier)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 450.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            val screenHeight = (maxHeight * 0.44f).coerceIn(240.dp, 340.dp)
            val wheelSize = minOf(maxWidth * 0.72f, (maxHeight - screenHeight - 40.dp)).coerceIn(200.dp, 286.dp)

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Recessed iPod Classic LCD bezel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight)
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClassicPodPalette.ScreenBezel)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (darkLcd) ClassicPodPalette.DarkScreenBg else ClassicPodPalette.LightScreenBg),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ClassicPodStatusBar(
                            title = screen.title,
                            isPlaying = isPlaying,
                            batteryPercent = batteryPercent,
                            dark = darkLcd,
                        )

                        AnimatedContent(
                            targetState = screen,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            transitionSpec = {
                                val forward = targetState.depth >= initialState.depth
                                val slideIn = slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                ) { width -> if (forward) width else -width / 3 }
                                val slideOut = slideOutHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                ) { width -> if (forward) -width / 3 else width }
                                (slideIn + fadeIn(tween(180))) togetherWith (slideOut + fadeOut(tween(180)))
                            },
                            label = "podScreenNav",
                        ) { activeScreen ->
                            when (activeScreen) {
                                PodScreen.NOW_PLAYING -> NowPlayingLcdContent(
                                    song = song,
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    trackNumber = (queueIndex.coerceAtLeast(0)) + 1,
                                    totalTracks = effectiveQueue.size,
                                    isLiked = isLiked,
                                    barMode = barMode,
                                    volumeFraction = volumeFraction,
                                    dark = darkLcd,
                                    onSeekFraction = { f ->
                                        clickFeedback(PodHapticKind.TICK)
                                        onSeekFraction(f)
                                    },
                                    onToggleLike = {
                                        clickFeedback(PodHapticKind.CLICK)
                                        onToggleLike()
                                    },
                                )

                                PodScreen.MAIN_MENU -> SplitMainMenuLcdContent(
                                    selectedIndex = menuCursor,
                                    song = song,
                                    queue = effectiveQueue,
                                    queueIndex = queueIndex,
                                    lyricsCount = lyrics?.count { !it.isGap } ?: 0,
                                    isLiked = isLiked,
                                    shuffleEnabled = shuffleEnabled,
                                    repeatMode = repeatMode,
                                    shellColor = shellColor,
                                    dark = darkLcd,
                                    onItemClick = { index ->
                                        clickFeedback(PodHapticKind.CLICK)
                                        menuCursor = index
                                        when (MainMenuItem.entries[index]) {
                                            MainMenuItem.PLAY_NEXT -> screen = PodScreen.PLAY_NEXT
                                            MainMenuItem.LYRICS -> screen = PodScreen.LYRICS
                                            MainMenuItem.NOW_PLAYING -> screen = PodScreen.NOW_PLAYING
                                            MainMenuItem.COVER_FLOW -> screen = PodScreen.COVER_FLOW
                                            MainMenuItem.LIKE -> onToggleLike()
                                            MainMenuItem.SHUFFLE -> onToggleShuffle()
                                            MainMenuItem.REPEAT -> onCycleRepeat()
                                            MainMenuItem.SHELL_COLOR -> screen = PodScreen.SHELL_COLOR
                                            MainMenuItem.EXIT -> onDismiss()
                                        }
                                    },
                                )

                                PodScreen.PLAY_NEXT -> QueueLcdContent(
                                    queue = effectiveQueue,
                                    currentPlayingIndex = queueIndex,
                                    selectedIndex = queueCursor.coerceIn(0, (effectiveQueue.size - 1).coerceAtLeast(0)),
                                    dark = darkLcd,
                                    onSelectTrack = { idx ->
                                        clickFeedback(PodHapticKind.CLICK)
                                        queueCursor = idx
                                        onJumpToQueueIndex(idx)
                                        screen = PodScreen.NOW_PLAYING
                                    },
                                )

                                PodScreen.LYRICS -> LyricsLcdContent(
                                    lyrics = lyrics.orEmpty().filter { !it.isGap },
                                    positionMs = positionMs,
                                    manualCursor = lyricsCursor,
                                    dark = darkLcd,
                                    onSelectLine = { line ->
                                        clickFeedback(PodHapticKind.TICK)
                                        if (durationMs > 0L && line.timeMs >= 0L) {
                                            onSeekFraction((line.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
                                        }
                                    },
                                )

                                PodScreen.COVER_FLOW -> CoverFlowLcdContent(
                                    queue = effectiveQueue,
                                    selectedIndex = coverFlowIndex.coerceIn(0, (effectiveQueue.size - 1).coerceAtLeast(0)),
                                    dark = darkLcd,
                                    onSelectIndex = { idx ->
                                        clickFeedback(if (idx == coverFlowIndex) PodHapticKind.CLICK else PodHapticKind.TICK)
                                        if (idx == coverFlowIndex) {
                                            onJumpToQueueIndex(idx)
                                            screen = PodScreen.NOW_PLAYING
                                        } else {
                                            coverFlowIndex = idx
                                        }
                                    },
                                )

                                PodScreen.SHELL_COLOR -> ShellColorLcdContent(
                                    selectedIndex = colorCursor,
                                    activeColor = shellColor,
                                    dark = darkLcd,
                                    onPickColor = { idx ->
                                        clickFeedback(PodHapticKind.TICK)
                                        colorCursor = idx
                                        onShellColorChange(ClassicPodColor.entries[idx])
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1.2f))

                // Rotary Click Wheel
                ClassicPodClickWheel(
                    style = shell,
                    isPlaying = isPlaying,
                    wheelSize = wheelSize,
                    onFeedback = clickFeedback,
                    onRotate = { delta ->
                        when (screen) {
                            PodScreen.NOW_PLAYING -> {
                                if (barMode == NowPlayingBarMode.SCRUB && durationMs > 0L) {
                                    val stepMs = (durationMs * 0.02f).toLong().coerceAtLeast(2500L)
                                    val nextFraction = ((positionMs + delta * stepMs).toFloat() / durationMs.toFloat())
                                        .coerceIn(0f, 1f)
                                    onSeekFraction(nextFraction)
                                } else {
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val nextVol = (curVol + delta).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    volumeFraction = nextVol.toFloat() / maxVol.toFloat()
                                    barMode = NowPlayingBarMode.VOLUME
                                    lastVolumeTouchMs = System.currentTimeMillis()
                                }
                            }

                            PodScreen.MAIN_MENU -> {
                                val count = MainMenuItem.entries.size
                                menuCursor = (menuCursor + delta).coerceIn(0, count - 1)
                            }

                            PodScreen.PLAY_NEXT -> {
                                if (effectiveQueue.isNotEmpty()) {
                                    queueCursor = (queueCursor + delta).coerceIn(0, effectiveQueue.lastIndex)
                                }
                            }

                            PodScreen.LYRICS -> {
                                val count = lyrics?.count { !it.isGap } ?: 0
                                if (count > 0) {
                                    lyricsCursor = (lyricsCursor + delta).coerceIn(0, count - 1)
                                }
                            }

                            PodScreen.COVER_FLOW -> {
                                if (effectiveQueue.isNotEmpty()) {
                                    coverFlowIndex = (coverFlowIndex + delta).coerceIn(0, effectiveQueue.lastIndex)
                                }
                            }

                            PodScreen.SHELL_COLOR -> {
                                val nextIdx = (colorCursor + delta).coerceIn(0, ClassicPodColor.entries.lastIndex)
                                colorCursor = nextIdx
                                onShellColorChange(ClassicPodColor.entries[nextIdx])
                            }
                        }
                    },
                    onSelect = {
                        when (screen) {
                            PodScreen.NOW_PLAYING -> {
                                barMode = when (barMode) {
                                    NowPlayingBarMode.PROGRESS -> NowPlayingBarMode.SCRUB
                                    NowPlayingBarMode.SCRUB -> NowPlayingBarMode.PROGRESS
                                    NowPlayingBarMode.VOLUME -> NowPlayingBarMode.PROGRESS
                                }
                            }

                            PodScreen.MAIN_MENU -> {
                                when (MainMenuItem.entries[menuCursor]) {
                                    MainMenuItem.PLAY_NEXT -> screen = PodScreen.PLAY_NEXT
                                    MainMenuItem.LYRICS -> screen = PodScreen.LYRICS
                                    MainMenuItem.NOW_PLAYING -> screen = PodScreen.NOW_PLAYING
                                    MainMenuItem.COVER_FLOW -> screen = PodScreen.COVER_FLOW
                                    MainMenuItem.LIKE -> onToggleLike()
                                    MainMenuItem.SHUFFLE -> onToggleShuffle()
                                    MainMenuItem.REPEAT -> onCycleRepeat()
                                    MainMenuItem.SHELL_COLOR -> screen = PodScreen.SHELL_COLOR
                                    MainMenuItem.EXIT -> onDismiss()
                                }
                            }

                            PodScreen.PLAY_NEXT -> {
                                onJumpToQueueIndex(queueCursor.coerceIn(0, effectiveQueue.lastIndex))
                                screen = PodScreen.NOW_PLAYING
                            }

                            PodScreen.LYRICS -> {
                                val line = lyrics.orEmpty().filter { !it.isGap }.getOrNull(lyricsCursor)
                                if (line != null && durationMs > 0L && line.timeMs >= 0L) {
                                    onSeekFraction((line.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
                                }
                            }

                            PodScreen.COVER_FLOW -> {
                                onJumpToQueueIndex(coverFlowIndex.coerceIn(0, effectiveQueue.lastIndex))
                                screen = PodScreen.NOW_PLAYING
                            }

                            PodScreen.SHELL_COLOR -> {
                                onShellColorChange(ClassicPodColor.entries[colorCursor])
                                screen = PodScreen.MAIN_MENU
                            }
                        }
                    },
                    onMenu = {
                        when (screen) {
                            PodScreen.MAIN_MENU -> onDismiss()
                            PodScreen.NOW_PLAYING -> {
                                barMode = NowPlayingBarMode.PROGRESS
                                screen = PodScreen.MAIN_MENU
                            }
                            PodScreen.PLAY_NEXT,
                            PodScreen.LYRICS,
                            PodScreen.COVER_FLOW,
                            PodScreen.SHELL_COLOR,
                            -> screen = PodScreen.MAIN_MENU
                        }
                    },
                    onMenuLongPress = { onDismiss() },
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                )

                Spacer(modifier = Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun ClassicPodStatusBar(
    title: String,
    isPlaying: Boolean,
    batteryPercent: Int,
    dark: Boolean,
) {
    val borderColor = if (dark) ClassicPodPalette.DarkStatusBorder else ClassicPodPalette.LightStatusBorder
    val titleColor = if (dark) ClassicPodPalette.DarkPrimaryText else ClassicPodPalette.LightPrimaryText

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(ClassicPodPalette.statusBarBrush(dark)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                tint = ClassicPodPalette.PlaybackBlue,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            ClassicBatteryGauge(percent = batteryPercent)
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(borderColor),
        )
    }
}

@Composable
private fun ClassicBatteryGauge(percent: Int) {
    val clamped = percent.coerceIn(0, 100) / 100f
    val fillBrush = if (percent <= 20) ClassicPodPalette.LowBatteryBrush else ClassicPodPalette.BatteryFillBrush

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(12.dp)
                .border(1.dp, ClassicPodPalette.BatteryOutline, RoundedCornerShape(1.5.dp))
                .background(ClassicPodPalette.BatteryTrackBrush)
                .padding(1.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .background(fillBrush),
            )
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(6.dp)
                .background(ClassicPodPalette.BatteryOutline),
        )
    }
}

@Composable
private fun NowPlayingLcdContent(
    song: Song,
    positionMs: Long,
    durationMs: Long,
    trackNumber: Int,
    totalTracks: Int,
    isLiked: Boolean,
    barMode: NowPlayingBarMode,
    volumeFraction: Float,
    dark: Boolean,
    onSeekFraction: (Float) -> Unit,
    onToggleLike: () -> Unit,
) {
    val primaryText = if (dark) ClassicPodPalette.DarkPrimaryText else ClassicPodPalette.LightPrimaryText
    val secondaryText = if (dark) ClassicPodPalette.DarkSecondaryText else ClassicPodPalette.LightSecondaryText
    val ratingColor = if (dark) ClassicPodPalette.DarkRatingIcon else ClassicPodPalette.LightRatingIcon
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        AnimatedContent(
            targetState = song,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
            label = "nowPlayingTrack",
        ) { currentSong ->
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReflectiveAlbumArt(
                    thumbnailUrl = currentSong.thumbnailUrl,
                    tilted = true,
                    dark = dark,
                    artSize = 112.dp,
                    reflectionHeight = 32.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = currentSong.title,
                        color = primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentSong.artist,
                        color = secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!currentSong.albumName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = currentSong.albumName.orEmpty(),
                            color = secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "$trackNumber of $totalTracks",
                            color = primaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isLiked) ClassicPodPalette.PlaybackBlue else ratingColor,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onToggleLike),
                        )
                    }
                }
            }
        }

        // Bottom bar: Progress / Scrub / Volume with smooth crossfade
        AnimatedContent(
            targetState = barMode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
            label = "bottomBarMode",
        ) { mode ->
            when (mode) {
                NowPlayingBarMode.PROGRESS, NowPlayingBarMode.SCRUB -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (mode == NowPlayingBarMode.SCRUB) {
                            Text(
                                text = "Scroll wheel to scrub",
                                color = secondaryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatClassicTime(positionMs),
                                color = primaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ClassicAquaBar(
                                fraction = progress,
                                dark = dark,
                                showDiamondThumb = mode == NowPlayingBarMode.SCRUB,
                                modifier = Modifier.weight(1f),
                                onTapFraction = onSeekFraction,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "-${formatClassicTime((durationMs - positionMs).coerceAtLeast(0L))}",
                                color = primaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                NowPlayingBarMode.VOLUME -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeDown,
                            contentDescription = null,
                            tint = primaryText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ClassicAquaBar(
                            fraction = volumeFraction,
                            dark = dark,
                            showDiamondThumb = false,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = primaryText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReflectiveAlbumArt(
    thumbnailUrl: String?,
    tilted: Boolean,
    dark: Boolean,
    artSize: Dp,
    reflectionHeight: Dp,
) {
    val overlayTop = if (dark) Color(0x73000000) else Color(0x66FFFFFF)
    val overlayBottom = if (dark) ClassicPodPalette.DarkScreenBg else ClassicPodPalette.LightScreenBg

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            if (tilted) {
                rotationY = 12f
                cameraDistance = 12f * density
            }
        },
    ) {
        Box(
            modifier = Modifier
                .size(artSize)
                .background(if (dark) Color(0xFF1C2026) else Color(0xFFF1EBEF)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Glossy inverted reflection below album art
        Box(
            modifier = Modifier
                .width(artSize)
                .height(reflectionHeight)
                .clipToBounds(),
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(artSize)
                    .graphicsLayer { scaleY = -1f },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(overlayTop, overlayBottom))),
            )
        }
    }
}

@Composable
private fun ClassicAquaBar(
    fraction: Float,
    dark: Boolean,
    showDiamondThumb: Boolean,
    modifier: Modifier = Modifier,
    onTapFraction: ((Float) -> Unit)? = null,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val borderColor = if (dark) ClassicPodPalette.DarkSliderBorder else ClassicPodPalette.LightSliderBorder

    BoxWithConstraints(
        modifier = modifier
            .height(16.dp)
            .border(1.dp, borderColor)
            .background(ClassicPodPalette.sliderTrackBrush(dark))
            .then(
                if (onTapFraction != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                onTapFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val fillWidth = maxWidth * clamped
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(fillWidth)
                .background(ClassicPodPalette.ProgressBrush),
        )
        if (showDiamondThumb) {
            val thumbOffset = (fillWidth - 6.dp).coerceIn(0.dp, (maxWidth - 12.dp).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .align(Alignment.CenterStart)
                    .size(12.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(Color.White)
                    .border(1.dp, ClassicPodPalette.SelectedBottomBorder),
            )
        }
    }
}

@Composable
private fun SplitMainMenuLcdContent(
    selectedIndex: Int,
    song: Song,
    queue: List<Song>,
    queueIndex: Int,
    lyricsCount: Int,
    isLiked: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    shellColor: ClassicPodColor,
    dark: Boolean,
    onItemClick: (Int) -> Unit,
) {
    val selectedItem = MainMenuItem.entries[selectedIndex.coerceIn(0, MainMenuItem.entries.lastIndex)]
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        listState.animateScrollToItem(selectedIndex.coerceIn(0, MainMenuItem.entries.lastIndex))
    }
    val repeatLabel = when (repeatMode) {
        Player.REPEAT_MODE_ONE -> "One"
        Player.REPEAT_MODE_ALL -> "All"
        else -> "Off"
    }
    val nextUpSong = queue.getOrNull(queueIndex + 1)

    Row(modifier = Modifier.fillMaxSize()) {
        // Left 50%: Scrollable Classic iPod menu list
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxHeight()) {
            itemsIndexed(MainMenuItem.entries) { idx, item ->
                val valueText = when (item) {
                    MainMenuItem.LIKE -> if (isLiked) "★" else "☆"
                    MainMenuItem.SHUFFLE -> if (shuffleEnabled) "On" else "Off"
                    MainMenuItem.REPEAT -> repeatLabel
                    MainMenuItem.SHELL_COLOR -> shellColor.label
                    else -> null
                }
                ClassicMenuRow(
                    title = item.label,
                    value = valueText,
                    selected = idx == selectedIndex,
                    dark = dark,
                    showChevron = valueText == null && item != MainMenuItem.EXIT,
                    onClick = { onItemClick(idx) },
                )
            }
        }

        // Right 50%: Animated Split Preview pane
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(ClassicPodPalette.splitPreviewBrush(dark)),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = selectedItem,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(200)) { it / 6 }) togetherWith
                        (fadeOut(tween(140)))
                },
                label = "splitPreview",
            ) { item ->
                when (item) {
                    MainMenuItem.PLAY_NEXT -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            if (nextUpSong != null) {
                                AsyncImage(
                                    model = nextUpSong.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .shadow(5.dp, RoundedCornerShape(4.dp))
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Up Next",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = nextUpSong.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = nextUpSong.artist,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${queue.size} songs in queue",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    MainMenuItem.NOW_PLAYING, MainMenuItem.COVER_FLOW -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            AsyncImage(
                                model = song.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .shadow(6.dp, RoundedCornerShape(4.dp))
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = song.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    MainMenuItem.SHELL_COLOR -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(shellColor.style.frameGradient))
                                    .border(2.dp, Color.White, CircleShape),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = shellColor.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    else -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (item == MainMenuItem.REPEAT && repeatMode == Player.REPEAT_MODE_ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    item.icon
                                },
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (item) {
                                    MainMenuItem.LYRICS -> if (lyricsCount > 0) "$lyricsCount synced lines" else "No lyrics found"
                                    MainMenuItem.LIKE -> if (isLiked) "Liked" else "Add to Likes"
                                    MainMenuItem.SHUFFLE -> if (shuffleEnabled) "Shuffle On" else "Shuffle Off"
                                    MainMenuItem.REPEAT -> "Repeat $repeatLabel"
                                    MainMenuItem.EXIT -> "Back to Storm"
                                    else -> item.label
                                },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsLcdContent(
    lyrics: List<LyricLine>,
    positionMs: Long,
    manualCursor: Int,
    dark: Boolean,
    onSelectLine: (LyricLine) -> Unit,
) {
    val primaryText = if (dark) ClassicPodPalette.DarkPrimaryText else ClassicPodPalette.LightPrimaryText
    val secondaryText = if (dark) ClassicPodPalette.DarkSecondaryText else ClassicPodPalette.LightSecondaryText

    if (lyrics.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No lyrics available for this track",
                color = secondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        return
    }

    val activeIdx = remember(lyrics, positionMs) {
        val found = lyrics.indexOfLast { it.timeMs <= positionMs + 150L }
        if (found >= 0) found else 0
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
    }
    LaunchedEffect(manualCursor) {
        if (manualCursor in lyrics.indices) {
            listState.animateScrollToItem(manualCursor)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(lyrics) { idx, line ->
            val isActive = idx == activeIdx
            val isHighlighted = idx == manualCursor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .then(
                        if (isActive) {
                            Modifier.background(ClassicPodPalette.selectionBrush(dark))
                        } else if (isHighlighted) {
                            Modifier.background(primaryText.copy(alpha = 0.08f))
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelectLine(line) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    text = line.text,
                    color = if (isActive) ClassicPodPalette.SelectedText else primaryText.copy(alpha = 0.78f),
                    fontSize = if (isActive) 13.sp else 12.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun QueueLcdContent(
    queue: List<Song>,
    currentPlayingIndex: Int,
    selectedIndex: Int,
    dark: Boolean,
    onSelectTrack: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        if (queue.isNotEmpty()) {
            listState.animateScrollToItem(selectedIndex.coerceIn(0, queue.lastIndex))
        }
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(queue) { idx, item ->
            ClassicMenuRow(
                title = "${idx + 1}. ${item.title}",
                value = if (idx == currentPlayingIndex) "▶" else null,
                selected = idx == selectedIndex,
                dark = dark,
                showChevron = false,
                onClick = { onSelectTrack(idx) },
            )
        }
    }
}

@Composable
private fun CoverFlowLcdContent(
    queue: List<Song>,
    selectedIndex: Int,
    dark: Boolean,
    onSelectIndex: (Int) -> Unit,
) {
    val primaryText = if (dark) ClassicPodPalette.DarkPrimaryText else ClassicPodPalette.LightPrimaryText
    val secondaryText = if (dark) ClassicPodPalette.DarkSecondaryText else ClassicPodPalette.LightSecondaryText
    val current = queue.getOrNull(selectedIndex) ?: return

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 3D Cover Flow carousel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val visibleRange = (selectedIndex - 2)..(selectedIndex + 2)
            visibleRange.forEach { idx ->
                val item = queue.getOrNull(idx) ?: return@forEach
                val rel = idx - selectedIndex
                val targetRotationY = when {
                    rel < 0 -> 52f
                    rel > 0 -> -52f
                    else -> 0f
                }
                val targetOffsetX = when {
                    rel == 0 -> 0.dp
                    rel < 0 -> (-68 + (rel + 1) * 28).dp
                    else -> (68 + (rel - 1) * 28).dp
                }
                val targetScale = if (rel == 0) 1f else 0.78f

                val rotY by animateFloatAsState(
                    targetValue = targetRotationY,
                    animationSpec = spring(stiffness = 225f, dampingRatio = 0.85f),
                    label = "cfRot_$idx",
                )
                val offsetX by animateDpAsState(
                    targetValue = targetOffsetX,
                    animationSpec = spring(stiffness = 225f, dampingRatio = 0.85f),
                    label = "cfOff_$idx",
                )
                val scale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(stiffness = 225f, dampingRatio = 0.85f),
                    label = "cfScale_$idx",
                )

                Box(
                    modifier = Modifier
                        .zIndex(10f - abs(rel))
                        .offset(x = offsetX)
                        .graphicsLayer {
                            rotationY = rotY
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 14f * density
                        }
                        .clickable { onSelectIndex(idx) },
                ) {
                    ReflectiveAlbumArt(
                        thumbnailUrl = item.thumbnailUrl,
                        tilted = false,
                        dark = dark,
                        artSize = 104.dp,
                        reflectionHeight = 26.dp,
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Text(
                text = current.title,
                color = primaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = current.artist,
                color = secondaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShellColorLcdContent(
    selectedIndex: Int,
    activeColor: ClassicPodColor,
    dark: Boolean,
    onPickColor: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        listState.animateScrollToItem(selectedIndex.coerceIn(0, ClassicPodColor.entries.lastIndex))
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(ClassicPodColor.entries) { idx, color ->
            ClassicMenuRow(
                title = color.label,
                value = if (color == activeColor) "✓" else null,
                selected = idx == selectedIndex,
                dark = dark,
                showChevron = false,
                onClick = { onPickColor(idx) },
            )
        }
    }
}

@Composable
private fun ClassicMenuRow(
    title: String,
    value: String? = null,
    selected: Boolean,
    dark: Boolean,
    showChevron: Boolean,
    onClick: () -> Unit,
) {
    val textColor = when {
        selected -> ClassicPodPalette.SelectedText
        dark -> ClassicPodPalette.DarkPrimaryText
        else -> ClassicPodPalette.LightPrimaryText
    }
    val dividerColor = if (dark) ClassicPodPalette.DarkDivider else ClassicPodPalette.LightDivider

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .then(
                if (selected) {
                    Modifier.background(ClassicPodPalette.selectionBrush(dark))
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
    ) {
        if (selected && !dark) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ClassicPodPalette.SelectedTopBorder),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ClassicPodPalette.SelectedBottomBorder),
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(dividerColor),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (value != null) {
                Text(
                    text = value,
                    color = if (selected) Color.White else textColor.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatClassicTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

private fun readMediaVolumeFraction(audioManager: AudioManager): Float {
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

private fun readBatteryPercent(context: Context): Int = runCatching {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
}.getOrDefault(100)

/**
 * Live miniature hardware preview of the Classic Pod shell + LCD + Click Wheel,
 * shown inside Settings → Appearance as the user customizes theme & shell colour.
 */
@Composable
fun ClassicPodMiniPreview(
    shellColor: ClassicPodColor,
    darkLcd: Boolean,
    customShellStyle: ClassicPodShellStyle? = null,
    currentSong: Song? = null,
    modifier: Modifier = Modifier,
) {
    val shell = customShellStyle ?: shellColor.style
    val frameBg = if (shell.solidFrameColor != null) {
        Modifier.background(shell.solidFrameColor)
    } else {
        Modifier.background(Brush.verticalGradient(shell.frameGradient))
    }
    val primaryText = if (darkLcd) ClassicPodPalette.DarkPrimaryText else ClassicPodPalette.LightPrimaryText
    val secondaryText = if (darkLcd) ClassicPodPalette.DarkSecondaryText else ClassicPodPalette.LightSecondaryText

    Box(
        modifier = modifier
            .width(146.dp)
            .height(228.dp)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .then(frameBg)
            .border(1.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Mini LCD
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ClassicPodPalette.ScreenBezel)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (darkLcd) ClassicPodPalette.DarkScreenBg else ClassicPodPalette.LightScreenBg),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Mini status bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(ClassicPodPalette.statusBarBrush(darkLcd))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Now Playing",
                            color = primaryText,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = ClassicPodPalette.PlaybackBlue,
                            modifier = Modifier.size(8.dp),
                        )
                    }
                    // Mini Now Playing body
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    rotationY = 12f
                                    cameraDistance = 10f * density
                                }
                                .clip(RoundedCornerShape(2.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF4B5563)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (currentSong?.thumbnailUrl != null) {
                                AsyncImage(
                                    model = currentSong.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentSong?.title ?: "Midnight City",
                                color = primaryText,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentSong?.artist ?: "M83",
                                color = secondaryText,
                                fontSize = 7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (currentSong != null) "Playing now" else "1 of 12",
                                color = secondaryText,
                                fontSize = 6.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    // Mini glossy Aqua bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .height(6.dp)
                            .background(ClassicPodPalette.sliderTrackBrush(darkLcd))
                            .border(0.5.dp, if (darkLcd) ClassicPodPalette.DarkSliderBorder else ClassicPodPalette.LightSliderBorder),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.58f)
                                .background(ClassicPodPalette.ProgressBrush),
                        )
                    }
                }
            }

            // Mini Click Wheel
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(shell.wheelBackground)
                    .border(1.dp, shell.wheelBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "MENU",
                    color = shell.buttonLabelColor,
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = null,
                    tint = shell.buttonLabelColor,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .size(10.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = shell.buttonLabelColor,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .size(10.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = shell.buttonLabelColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .size(10.dp),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(shell.centerButtonGradient))
                        .border(0.75.dp, shell.wheelBorder, CircleShape),
                )
            }
        }
    }
}
