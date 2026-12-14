package com.music.storm.ui.player.poster

import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil3.compose.AsyncImage
import com.music.storm.data.lyrics.LyricAlignment
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.model.Song
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.PosterBackgroundStyle
import com.music.storm.playback.PlaybackPosition
import com.music.storm.playback.audio.LiveAudioSpectrum
import com.music.storm.ui.components.MenuFrostDark
import com.music.storm.ui.components.menuAnchor
import com.music.storm.ui.components.optimizedHazeEffect
import com.music.storm.ui.launch.BlurEffectCache
import com.music.storm.ui.player.FullArtworkBlurBackdrop
import com.music.storm.ui.player.PlayerBackHandler
import com.music.storm.ui.player.SyncedLyricsPanel
import com.music.storm.ui.player.rememberFullArtworkBlurImage
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Bidi
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

// ---- 1:1 Mochy-Music Poster constants ----------------------------------------------------------

private val VisualizerRoom = 60.dp
private val VisualizerRoomSideways = 40.dp
private val RingPush = 34.dp
private val TurntablePillWidth = 59.dp
private val TurntablePillHeight = 42.dp
private val TurntablePillGap = 11.dp
private val PosterChevronSize = 43.dp
private val PillFill = Color.White.copy(alpha = 0.08f)

private val ExpandSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 340f)
private val CollapseSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 170f)
private const val StartPeekMs = 3_000L
private const val ReleasePeekMs = 1_400L

private const val MinInterludeGapMs = 4_000L
private const val EnterLeadMs = 420L
private const val EnterMs = 560f
private const val EnterStaggerMs = 65f
private const val ExitMs = 460f
private const val ExitStaggerMs = 40f
private const val RiseShare = 0.55f
private const val RiseLeadChars = 0.8f
private const val RiseSpanChars = 3.2f
private const val GapExitDelayMs = 450L
private const val ActiveFadeMs = 450f
private const val GlowAlpha = 0.6f
private const val GlowSoftness = 0.13f
private const val GlowTrailChars = 2.5f
private const val GlowRest = 0.3f
private const val GlowRes = 0.5f
private const val GlowCutoff = 0.04f
private const val BlurShownPx = 0.5f
private const val TitleSpacing = 0.24f

// ---- Live frame-interpolated clock -------------------------------------------------------------

@Stable
internal class PosterClock {
    var positionMs by mutableLongStateOf(0L)
}

@Composable
private fun rememberPosterClock(position: PlaybackPosition, isPlaying: Boolean, durationMs: Long): PosterClock {
    val clock = remember { PosterClock() }
    val currentPos by rememberUpdatedState(position)
    val currentDuration by rememberUpdatedState(durationMs)
    LaunchedEffect(position, isPlaying) {
        clock.positionMs = currentPos.positionMs
        if (!isPlaying) return@LaunchedEffect
        val anchorMs = currentPos.positionMs
        val anchorNanos = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                val elapsedMs = ((now - anchorNanos) / 1_000_000L).coerceAtLeast(0L)
                val next = anchorMs + elapsedMs
                clock.positionMs = if (currentDuration > 0L) next.coerceAtMost(currentDuration) else next
            }
        }
    }
    return clock
}

// ---- Main Poster Style Player Screen (1:1 Mochy-Music) -----------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PosterPlayerScreen(
    song: Song,
    isPlaying: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    isLiked: Boolean,
    lyrics: List<LyricLine>,
    visualizerEnabled: Boolean,
    visualizerScale: Float,
    backgroundStyle: PosterBackgroundStyle,
    seekArcEnabled: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenSongMenu: () -> Unit,
    onOpenFullLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    castOpen: Boolean = false,
    onOpenCast: (() -> Unit)? = null,
    onDismissCast: () -> Unit = {},
    audioPipelineOpen: Boolean = false,
    onOpenAudioPipeline: (() -> Unit)? = null,
    onDismissAudioPipeline: () -> Unit = {},
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val tablet = configuration.smallestScreenWidthDp >= 600
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val posterHaze = remember { HazeState() }
    val ring = rememberCoverRingState()
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var localCastOpen by remember { mutableStateOf(false) }
    var localAudioPipelineOpen by remember { mutableStateOf(false) }
    val showCast = castOpen || localCastOpen
    val showAudioPipeline = audioPipelineOpen || localAudioPipelineOpen
    val openCastAction: () -> Unit = {
        if (onOpenCast != null) onOpenCast() else localCastOpen = true
    }
    val dismissCastAction: () -> Unit = {
        localCastOpen = false
        onDismissCast()
    }
    val openAudioPipelineAction: () -> Unit = {
        if (onOpenAudioPipeline != null) onOpenAudioPipeline() else localAudioPipelineOpen = true
    }
    val dismissAudioPipelineAction: () -> Unit = {
        localAudioPipelineOpen = false
        onDismissAudioPipeline()
    }
    var fullLyricsOpen by remember { mutableStateOf(false) }
    val lyricsReveal = remember { Animatable(0f) }
    val lyricsSpring = remember {
        spring<Float>(dampingRatio = 0.86f, stiffness = 280f)
    }

    val isForeground = com.music.storm.ui.rememberIsForeground()
    val posterClockVisible by remember {
        derivedStateOf { !fullLyricsOpen || lyricsReveal.value < 0.99f }
    }
    val clock = rememberPosterClock(position, isPlaying && posterClockVisible && isForeground, durationMs)

    val syncedLines = remember(lyrics) {
        lyrics.filter { it.text.isNotBlank() && !it.isGap }
    }

    val closeFullLyrics: () -> Unit = {
        fullLyricsOpen = false
        scope.launch {
            lyricsReveal.animateTo(0f, lyricsSpring)
        }
    }

    val onLyricsDragProgress: (Float) -> Unit = { progress ->
        if (menuOpen) menuOpen = false
        scope.launch {
            lyricsReveal.snapTo(progress.coerceIn(0f, 1f))
        }
    }

    val onLyricsDragEnd: (Boolean) -> Unit = { shouldOpen ->
        fullLyricsOpen = shouldOpen
        scope.launch {
            lyricsReveal.animateTo(if (shouldOpen) 1f else 0f, lyricsSpring)
        }
    }

    LaunchedEffect(syncedLines.isEmpty()) {
        if (syncedLines.isEmpty() && (fullLyricsOpen || lyricsReveal.value > 0f)) {
            fullLyricsOpen = false
            lyricsReveal.animateTo(0f, lyricsSpring)
        }
    }

    PlayerBackHandler(enabled = showCast || showAudioPipeline || menuOpen || fullLyricsOpen) {
        when {
            showCast -> dismissCastAction()
            showAudioPipeline -> dismissAudioPipelineAction()
            menuOpen -> menuOpen = false
            fullLyricsOpen -> closeFullLyrics()
        }
    }

    // Peek seek arc when track starts playing or changes (1:1 CoverRing).
    LaunchedEffect(song.videoId, isPlaying, seekArcEnabled) {
        if (seekArcEnabled && isPlaying && !ring.held && !fullLyricsOpen) {
            ring.peek(StartPeekMs)
        }
    }

    val blurArt = rememberFullArtworkBlurImage(
        imageUrl = song.thumbnailUrl,
        prepare = backgroundStyle != PosterBackgroundStyle.PURE_BLACK,
    )

    val lyricsOverlayShown by remember {
        derivedStateOf { fullLyricsOpen || lyricsReveal.value > 0.005f }
    }
    val lyricsActive by rememberUpdatedState(lyricsOverlayShown)

    // Swipe down to dismiss, swipe left/right to skip track (disabled while full lyrics are open).
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var horizontalDragX by remember { mutableFloatStateOf(0f) }

    val posterVisualTransform: GraphicsLayerScope.() -> Unit = {
        val p = lyricsReveal.value
        alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
        val s = 1f - 0.06f * p
        scaleX = s
        scaleY = s
        translationY = -34.dp.toPx() * p
        renderEffect = if (!reduceDynamicBlur && p > 0.02f) {
            BlurEffectCache.element((p * 14f).dp.toPx())
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dismissDragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (!lyricsActive) dismissDragY += dragAmount
                    },
                    onDragEnd = {
                        if (!lyricsActive && dismissDragY > 140f) onDismiss()
                        dismissDragY = 0f
                    },
                    onDragCancel = { dismissDragY = 0f },
                )
            }
            .pointerInput(onNext, onPrevious) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDragX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!lyricsActive) horizontalDragX += dragAmount
                    },
                    onDragEnd = {
                        if (!lyricsActive) {
                            if (horizontalDragX < -130f) onNext()
                            else if (horizontalDragX > 130f) onPrevious()
                        }
                        horizontalDragX = 0f
                    },
                    onDragCancel = { horizontalDragX = 0f },
                )
            },
    ) {
        val direction = LocalLayoutDirection.current
        val navAndCutout = WindowInsets.navigationBars.union(WindowInsets.displayCutout).asPaddingValues()
        val statusTop = WindowInsets.statusBarsIgnoringVisibility
            .union(WindowInsets.displayCutout)
            .asPaddingValues()
            .calculateTopPadding()

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val landscape = w > h
            val insetTop = if (landscape) 0.dp else statusTop
            val insetEnd = navAndCutout.calculateEndPadding(direction)
            val insetBottom = navAndCutout.calculateBottomPadding()
            val shortSideDp = minOf(w.value, h.value)
            fun responsiveSp(frac: Float, minSp: Float, maxSp: Float): TextUnit =
                (shortSideDp * frac).coerceIn(minSp, maxSp).sp

            // Haze source container: backdrop + poster artwork/ring + full lyrics live inside,
            // while top-right circular glass controls sit outside as siblings so Haze samples
            // real cover art & background pixels behind every circular button.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!reduceDynamicBlur) Modifier.hazeSource(posterHaze) else Modifier),
            ) {
                // 1. Background layer (customizable in Appearance)
                when (backgroundStyle) {
                    PosterBackgroundStyle.COVER_GRADIENT -> {
                        FullArtworkBlurBackdrop(blurArt, Modifier.fillMaxSize())
                    }
                    PosterBackgroundStyle.DARK_GRADIENT -> {
                        FullArtworkBlurBackdrop(blurArt, Modifier.fillMaxSize())
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.25f),
                                        0.55f to Color.Black.copy(alpha = 0.62f),
                                        1f to Color.Black.copy(alpha = 0.86f),
                                    ),
                                ),
                        )
                    }
                    PosterBackgroundStyle.PURE_BLACK -> {
                        Box(Modifier.fillMaxSize().background(Color.Black))
                    }
                }

                // Subtle contrast scrim fading in smoothly behind full lyrics over bright artwork.
                if (backgroundStyle == PosterBackgroundStyle.COVER_GRADIENT) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val p = lyricsReveal.value
                                if (p > 0.005f) {
                                    drawRect(Color.Black.copy(alpha = 0.28f * p))
                                }
                            },
                    )
                }

                // 2. Poster main content
                if (!landscape) {
                    val posterW = if (tablet) minOf(w, h * 0.48f) else w
                    CircleCover(
                        url = song.thumbnailUrl,
                        center = Offset(0.13f, 0.06f),
                        radius = 1.14f,
                        unit = posterW,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(posterW * 1.22f)
                            .graphicsLayer(posterVisualTransform),
                    )

                    val wPx = with(density) { posterW.toPx() }
                    CoverRing(
                        state = ring,
                        circle = RingCircle(Offset(0.13f * wPx, 0.06f * wPx), 1.14f * wPx),
                        visualizer = visualizerEnabled,
                        visualizerScale = visualizerScale,
                        seekArc = seekArcEnabled,
                        live = !fullLyricsOpen,
                        isPlaying = isPlaying,
                        durationMs = durationMs,
                        clock = clock,
                        onSeekMs = onSeekMs,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(posterVisualTransform),
                    )

                    val bottom = insetBottom + 36.dp
                    val baseLyricsSize = responsiveSp(0.12f, 34f, 56f)
                    val smallTitleSize = responsiveSp(0.05f, 17f, 22f)
                    val artistSize = responsiveSp(0.034f, 12f, 15f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = (posterW * 1.24f).coerceAtMost(h * 0.6f) + (if (visualizerEnabled) VisualizerRoom else 0.dp),
                                start = 28.dp,
                                end = 22.dp + TurntablePillWidth + 16.dp,
                                bottom = bottom,
                            ),
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            PosterText(
                                lines = syncedLines,
                                clock = clock,
                                title = song.title,
                                artist = song.artist,
                                baseSize = baseLyricsSize,
                                smallTitle = smallTitleSize,
                                artistSize = artistSize,
                                gap = 12.dp,
                                push = { Offset(0f, ring.expand.value * with(density) { RingPush.toPx() }) },
                                visualTransform = posterVisualTransform,
                                onLyricsDragProgress = onLyricsDragProgress,
                                onLyricsDragEnd = onLyricsDragEnd,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 22.dp, bottom = bottom)
                            .graphicsLayer(posterVisualTransform),
                    ) {
                        PosterPills(
                            isPlaying = isPlaying,
                            isLiked = isLiked,
                            onToggleLike = onToggleLike,
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            horizontal = false,
                        )
                    }
                } else {
                    val posterH = if (tablet) minOf(h, w * 0.45f) else h
                    CircleCover(
                        url = song.thumbnailUrl,
                        center = Offset(0.04f, 0.30f),
                        radius = 0.953f,
                        unit = posterH,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(posterH)
                            .graphicsLayer(posterVisualTransform),
                    )

                    val hPx = with(density) { posterH.toPx() }
                    CoverRing(
                        state = ring,
                        circle = RingCircle(Offset(0.04f * hPx, 0.30f * hPx), 0.953f * hPx),
                        visualizer = visualizerEnabled,
                        visualizerScale = visualizerScale,
                        seekArc = seekArcEnabled,
                        live = !fullLyricsOpen,
                        isPlaying = isPlaying,
                        durationMs = durationMs,
                        clock = clock,
                        onSeekMs = onSeekMs,
                        side = RingSide.Right,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(posterVisualTransform),
                    )

                    val baseLyricsSize = responsiveSp(0.095f, 28f, 46f)
                    val smallTitleSize = responsiveSp(0.05f, 17f, 22f)
                    val artistSize = responsiveSp(0.034f, 12f, 15f)

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(
                                start = maxOf(posterH * 1.08f, w * (if (tablet) 0.48f else 0.5f)) +
                                    (if (visualizerEnabled) VisualizerRoomSideways else 0.dp),
                                end = 24.dp + insetEnd,
                                top = 18.dp + maxOf(PosterChevronSize, TurntablePillHeight) + 18.dp,
                                bottom = 20.dp,
                            ),
                    ) {
                        Column(Modifier.fillMaxHeight()) {
                            PosterText(
                                lines = syncedLines,
                                clock = clock,
                                title = song.title,
                                artist = song.artist,
                                baseSize = baseLyricsSize,
                                smallTitle = smallTitleSize,
                                artistSize = artistSize,
                                gap = 8.dp,
                                push = { Offset(ring.expand.value * with(density) { RingPush.toPx() }, 0f) },
                                visualTransform = posterVisualTransform,
                                onLyricsDragProgress = onLyricsDragProgress,
                                onLyricsDragEnd = onLyricsDragEnd,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 20.dp + insetEnd + PosterChevronSize + 8.dp)
                            .graphicsLayer(posterVisualTransform),
                    ) {
                        PosterPills(
                            isPlaying = isPlaying,
                            isLiked = isLiked,
                            onToggleLike = onToggleLike,
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            horizontal = true,
                        )
                    }
                }

                // 3. Embedded full lyrics view (default player's SyncedLyricsPanel animation)
                if (lyricsOverlayShown && syncedLines.isNotEmpty()) {
                    PosterFullLyricsOverlay(
                        song = song,
                        lyrics = lyrics,
                        position = position,
                        isPlaying = isPlaying,
                        isLiked = isLiked,
                        reveal = { lyricsReveal.value },
                        centerFocus = landscape || tablet,
                        insetTop = insetTop,
                        insetBottom = insetBottom,
                        insetEnd = insetEnd,
                        onSeekMs = onSeekMs,
                        onToggleLike = onToggleLike,
                        onPrevious = onPrevious,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onClose = closeFullLyrics,
                        onDragProgress = onLyricsDragProgress,
                        onDragEnd = onLyricsDragEnd,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 4. Top-right circular glass controls (OUTSIDE hazeSource so Haze samples real artwork & backdrop)
            val topMenuPaddingTop = if (landscape) 18.dp else insetTop + 16.dp
            val topMenuPaddingEnd = if (landscape) 20.dp + insetEnd else 22.dp
            val showTopMenu by remember { derivedStateOf { lyricsReveal.value < 0.7f } }
            val showLyricsClose by remember { derivedStateOf { lyricsReveal.value > 0.2f } }

            if (showTopMenu) {
                PosterTopMenu(
                    open = menuOpen,
                    onToggle = { menuOpen = !menuOpen },
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onOpenLyrics = { menuOpen = false; onOpenFullLyrics() },
                    onOpenQueue = { menuOpen = false; onOpenQueue() },
                    onOpenCast = { menuOpen = false; openCastAction() },
                    onOpenAudioPipeline = { menuOpen = false; openAudioPipelineAction() },
                    onOpenSongMenu = { menuOpen = false; onOpenSongMenu() },
                    hazeState = posterHaze,
                    reduceDynamicBlur = reduceDynamicBlur,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = topMenuPaddingTop, end = topMenuPaddingEnd)
                        .graphicsLayer {
                            val p = lyricsReveal.value
                            alpha = (1f - p * 1.8f).coerceIn(0f, 1f)
                            val s = 1f - 0.14f * p
                            scaleX = s
                            scaleY = s
                        },
                )
            }

            if (showLyricsClose) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = topMenuPaddingTop, end = topMenuPaddingEnd)
                        .graphicsLayer {
                            val p = lyricsReveal.value
                            val a = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                            alpha = a
                            val s = 0.86f + 0.14f * a
                            scaleX = s
                            scaleY = s
                        }
                        .size(PosterChevronSize)
                        .posterGlassCircle(
                            hazeState = posterHaze,
                            reduceDynamicBlur = reduceDynamicBlur,
                            active = false,
                        )
                        .clickable(onClick = closeFullLyrics),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            if (showCast) {
                com.music.storm.ui.components.CastDialog(
                    hazeState = posterHaze,
                    onDismiss = dismissCastAction,
                )
            }

            if (showAudioPipeline) {
                com.music.storm.ui.components.AudioPipelineDialog(
                    hazeState = posterHaze,
                    isPlaying = isPlaying,
                    onDismiss = dismissAudioPipelineAction,
                )
            }
        }
    }
}

// ---- Circle Cover (1:1 Mochy-Music) ------------------------------------------------------------

@Composable
private fun CircleCover(
    url: String?,
    center: Offset,
    radius: Float,
    unit: Dp,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val unitPx = with(density) { unit.toPx() }
    val c = Offset(center.x * unitPx, center.y * unitPx)
    val r = radius * unitPx
    val shape = remember(c, r) {
        GenericShape { _, _ -> addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    }
    Box(
        modifier = modifier.drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    0.9f to Color.Black.copy(alpha = 0.22f),
                    1f to Color.Transparent,
                    center = c + Offset(0f, 10.dp.toPx()),
                    radius = r * 1.06f,
                ),
                radius = r * 1.06f,
                center = c + Offset(0f, 10.dp.toPx()),
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color(0xFF1A1A1E))
                .drawWithContent {
                    drawContent()
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.82f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.28f),
                            center = c,
                            radius = r,
                        ),
                        radius = r,
                        center = c,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!url.isNullOrBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(64.dp),
                )
            }
        }
    }
}

// ---- CoverRing: Curved Visualizer + Curved Rim Seek Arc (1:1 Mochy-Music) ----------------------

@Immutable
private data class RingCircle(val center: Offset, val radius: Float)

private enum class RingSide { Bottom, Right }

@Stable
private class CoverRingState(private val scope: CoroutineScope) {
    val expand = Animatable(0f)
    var scrubMs by mutableLongStateOf(-1L)
    var held = false
    private var job: Job? = null

    fun peek(forMs: Long) {
        job?.cancel()
        job = scope.launch {
            expand.animateTo(1f, ExpandSpring)
            delay(forMs)
            if (!held) expand.animateTo(0f, CollapseSpring)
        }
    }

    fun grab() {
        job?.cancel()
        held = true
        job = scope.launch { expand.animateTo(1f, ExpandSpring) }
    }

    fun letGo(afterMs: Long) {
        held = false
        peek(afterMs)
    }
}

@Composable
private fun rememberCoverRingState(): CoverRingState {
    val scope = rememberCoroutineScope()
    return remember(scope) { CoverRingState(scope) }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun CoverRing(
    state: CoverRingState,
    circle: RingCircle,
    visualizer: Boolean,
    visualizerScale: Float,
    seekArc: Boolean,
    live: Boolean,
    isPlaying: Boolean,
    durationMs: Long,
    clock: PosterClock,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
    side: RingSide = RingSide.Bottom,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val labelStyle = remember {
        TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color.White)
    }
    val currentCircle by rememberUpdatedState(circle)
    val currentDuration by rememberUpdatedState(durationMs)
    val currentOnSeek by rememberUpdatedState(onSeekMs)

    val bars = remember { BarLevels() }
    val frame = remember { mutableLongStateOf(0L) }

    LaunchedEffect(visualizer, live, isPlaying) {
        if (!visualizer || !live) {
            bars.clear()
            frame.longValue++
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.1f)
            last = now
            val pos = clock.positionMs
            val heard = isPlaying && LiveAudioSpectrum.instance.read(pos, bars.target(bars.count))
            if (!heard) {
                if (isPlaying) {
                    // Subtle musical fallback if audio bypasses local PCM sink (e.g. Cast/offload).
                    val tSec = now / 1_000_000_000.0
                    val target = bars.target(bars.count)
                    for (i in target.indices) {
                        val f = i.toFloat() / target.size.coerceAtLeast(1)
                        val wave = (0.38 + 0.28 * sin(tSec * 3.8 + i * 0.55) * cos(tSec * 2.1 - f * 4.5)).toFloat()
                        target[i] = wave.coerceIn(0.06f, 0.72f)
                    }
                } else {
                    bars.silence()
                }
            }
            bars.ease(dt)
            frame.longValue = now
            if (!isPlaying && bars.settled()) break
        }
    }

    Spacer(
        modifier = modifier
            .then(
                if (!live || !seekArc) Modifier else Modifier.pointerInput(side) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
                        val c = currentCircle
                        val geometry = RingGeometry(c, Size(size.width.toFloat(), size.height.toFloat()), density, side)
                        if (!geometry.onBand(down.position)) return@awaitEachGesture
                        val dur = currentDuration.takeIf { it > 0L } ?: return@awaitEachGesture
                        state.grab()
                        var travel = Offset.Zero
                        var scrubbing = false
                        var lastTick = -1L
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (!scrubbing) {
                                travel += change.positionChange()
                                if (travel.getDistance() < slop) continue
                                val along = geometry.alongness(change.position, travel)
                                if (along < 0.55f) {
                                    state.letGo(250L)
                                    return@awaitEachGesture
                                }
                                scrubbing = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                            val ms = (dur * geometry.fractionAt(change.position)).toLong()
                            state.scrubMs = ms
                            val tick = ms / 10_000L
                            if (tick != lastTick) {
                                if (lastTick >= 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastTick = tick
                            }
                        }
                        if (scrubbing && state.scrubMs >= 0L) {
                            currentOnSeek(state.scrubMs.coerceIn(0L, dur))
                        }
                        state.letGo(ReleasePeekMs)
                        scope.launch {
                            delay(400)
                            if (!state.held) state.scrubMs = -1L
                        }
                    }
                },
            )
            .drawBehind {
                frame.longValue
                val c = currentCircle
                val geometry = RingGeometry(c, size, density, side)
                val e = if (seekArc) state.expand.value else 0f
                if (visualizer) {
                    drawBars(geometry, bars, e, preview = !live, intensityScale = visualizerScale)
                }
                if (seekArc) {
                    val dur = currentDuration.takeIf { it > 0L } ?: 0L
                    val at = when {
                        state.scrubMs >= 0L -> state.scrubMs
                        live -> clock.positionMs
                        else -> (dur * 0.38f).toLong()
                    }
                    drawSeekArc(
                        geometry,
                        e,
                        if (dur > 0L) at.toFloat() / dur else 0.38f,
                        at,
                        dur,
                        measurer,
                        labelStyle,
                    )
                }
            },
    )
}

private class RingGeometry(val circle: RingCircle, val size: Size, density: Float, val side: RingSide) {
    private val dp = density
    val center get() = circle.center
    val radius get() = circle.radius

    fun barRadius(e: Float) = radius + ringLerp(-15f, 22f, e) * dp

    fun angleAtX(x: Float, r: Float): Float {
        val dx = (x - center.x).coerceIn(-r * 0.999f, r * 0.999f)
        return Math.toDegrees(atan2(sqrt(r * r - dx * dx), dx).toDouble()).toFloat()
    }

    fun angleAtY(y: Float, r: Float): Float {
        val dy = (y - center.y).coerceIn(-r * 0.999f, r * 0.999f)
        return Math.toDegrees(atan2(dy, sqrt(r * r - dy * dy)).toDouble()).toFloat()
    }

    fun span(r: Float, from: Float, to: Float): Pair<Float, Float> = when (side) {
        RingSide.Bottom -> angleAtX(from, r) to angleAtX(size.width - to, r)
        RingSide.Right -> angleAtY(from, r) to angleAtY(size.height - to, r)
    }

    fun barEnds(e: Float): Pair<Float, Float> =
        span(barRadius(e), ringLerp(26f, 64f, e) * dp, ringLerp(26f, 52f, e) * dp)

    fun barsSpan(): Pair<Float, Float> = when (side) {
        RingSide.Bottom -> span(radius, 14f * dp, 10f * dp)
        RingSide.Right -> span(radius, 10f * dp, 10f * dp)
    }

    fun onBand(p: Offset): Boolean {
        val d = hypot(p.x - center.x, p.y - center.y)
        if (d < radius - 46f * dp || d > radius + 50f * dp) return false
        val (start, end) = barEnds(0f)
        val a = angleOf(p)
        return a in (minOf(start, end) - 4f)..(maxOf(start, end) + 4f)
    }

    fun angleOf(p: Offset) = Math.toDegrees(atan2((p.y - center.y).toDouble(), (p.x - center.x).toDouble())).toFloat()

    fun alongness(p: Offset, move: Offset): Float {
        val rx = p.x - center.x
        val ry = p.y - center.y
        val rl = hypot(rx, ry).coerceAtLeast(1f)
        val ml = move.getDistance().coerceAtLeast(1f)
        val across = abs((move.x * rx + move.y * ry) / (rl * ml))
        return sqrt((1f - across * across).coerceAtLeast(0f))
    }

    fun fractionAt(p: Offset): Float {
        val (start, end) = barEnds(1f)
        return ((angleOf(p) - start) / (end - start)).coerceIn(0f, 1f)
    }
}

private class BarLevels {
    var count = 28
        private set
    private var targets = FloatArray(count)
    var shown = FloatArray(count)
        private set
    private var ceiling = 0.6f

    fun resize(n: Int) {
        if (n == count) return
        count = n
        targets = FloatArray(n)
        shown = FloatArray(n)
    }

    fun target(n: Int): FloatArray {
        resize(n)
        return targets
    }

    fun silence() = java.util.Arrays.fill(targets, 0f)

    fun clear() {
        silence()
        java.util.Arrays.fill(shown, 0f)
    }

    fun settled() = shown.all { it < 0.002f }

    fun ease(dt: Float) {
        var loudest = 0f
        for (v in targets) loudest = maxOf(loudest, v)
        ceiling = if (loudest > ceiling) loudest else maxOf(0.35f, ceiling - dt * 0.12f)
        val floor = ceiling - Range
        val rise = 1f - exp(-dt / 0.045f)
        val fall = 1f - exp(-dt / 0.17f)
        for (i in 0 until count) {
            val level = ((targets[i] - floor) / Range).coerceIn(0f, 1f)
            val shaped = level * level * (3f - 2f * level)
            val current = shown[i]
            shown[i] = current + (shaped - current) * (if (shaped > current) rise else fall)
        }
    }

    private companion object {
        const val Range = 0.62f
    }
}

private fun DrawScope.drawBars(
    g: RingGeometry,
    bars: BarLevels,
    e: Float,
    preview: Boolean,
    intensityScale: Float = 1f,
) {
    val r = g.radius
    val (start, end) = g.barsSpan()
    val spanRad = Math.toRadians(abs(start - end).toDouble()).toFloat()
    val count = ((r * spanRad) / 21.dp.toPx()).toInt().coerceIn(12, 40)
    bars.resize(count)
    val thickness = 5.dp.toPx()
    val gap = (13f + 34f * e).dp.toPx()
    val minLength = 4.dp.toPx()
    val maxLength = (50f * intensityScale.coerceIn(0.4f, 1.8f)).dp.toPx()
    val alpha = 0.55f * (1f - 0.5f * e)
    val color = Color.White.copy(alpha = alpha)
    for (i in 0 until count) {
        val t = if (count == 1) 0f else i / (count - 1f)
        val degrees = start + (end - start) * t
        val rad = degrees * (PI.toFloat() / 180f)
        val dir = Offset(cos(rad), sin(rad))
        val level = if (preview) 0.35f + 0.3f * sin(i * 0.9f) * sin(i * 0.37f + 1f) else bars.shown[i]
        val taper = if (g.side == RingSide.Bottom) 0.65f + 0.35f * t.coerceAtMost(0.3f) / 0.3f else 1f
        val length = minLength + (maxLength - minLength) * level * taper
        val inner = g.center + dir * (r + gap)
        drawLine(color, inner, inner + dir * length, strokeWidth = thickness, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSeekArc(
    g: RingGeometry,
    e: Float,
    fraction: Float,
    positionMs: Long,
    durationMs: Long,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val r = g.barRadius(e)
    val (start, end) = g.barEnds(e)
    val sweep = end - start
    val stroke = ringLerp(3f, 7f, e).dp.toPx()
    val topLeft = g.center - Offset(r, r)
    val arcSize = Size(r * 2f, r * 2f)
    val ink = ringLerp(0.3f, 1f, e)
    drawArc(
        color = Color.White.copy(alpha = 0.38f * ink),
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    val played = sweep * fraction.coerceIn(0f, 1f)
    drawArc(
        color = Color.White.copy(alpha = 0.96f * ink),
        startAngle = start,
        sweepAngle = if (abs(played) < 0.01f) 0.01f * sign(sweep) else played,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    val shown = ((e - 0.3f) / 0.7f).coerceIn(0f, 1f)
    if (shown <= 0.001f || durationMs <= 0L) return
    val toward = sign(sweep)
    ringLabel(formatRingTime(positionMs), g, start, r, outward = -toward, shown, measurer, labelStyle)
    ringLabel(formatRingTime(durationMs), g, end, r, outward = toward, shown, measurer, labelStyle)
}

private fun DrawScope.ringLabel(
    text: String,
    g: RingGeometry,
    endDegrees: Float,
    r: Float,
    outward: Float,
    shown: Float,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    val layout = measurer.measure(text, style)
    val gapPx = (layout.size.width / 2f) + (8f + 10f * (1f - shown)).dp.toPx()
    val gapDegrees = Math.toDegrees((gapPx / r).toDouble()).toFloat()
    val degrees = endDegrees + outward * gapDegrees
    val rad = degrees * (PI.toFloat() / 180f)
    val at = g.center + Offset(cos(rad), sin(rad)) * r
    val s = 0.86f + 0.14f * shown
    var turn = degrees - 90f
    while (turn > 90f) turn -= 180f
    while (turn < -90f) turn += 180f
    rotate(turn, at) {
        scale(s, s, at) {
            drawText(
                layout,
                topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f),
                alpha = shown,
            )
        }
    }
}

private fun formatRingTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}

private fun ringLerp(a: Float, b: Float, t: Float) = a + (b - a) * t

// ---- PosterText + ExpressiveTitle + ExpressiveLyrics + CreditLine (1:1 Mochy-Music) ------------

private fun posterType(size: TextUnit, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontSize = size,
    lineHeight = size * 0.96f,
    fontWeight = weight,
    letterSpacing = (-0.035).em,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    textMotion = TextMotion.Animated,
)

private fun isRtlText(text: CharSequence): Boolean =
    TextDirectionHeuristicsCompat.FIRSTSTRONG_LTR.isRtl(text, 0, text.length)

private fun wordScales(words: List<String>): FloatArray {
    val emphasised = words.withIndex()
        .filter { it.value.length >= 3 }
        .minByOrNull { it.value.length }?.index ?: -1
    return FloatArray(words.size) { i ->
        val length = words[i].length
        when {
            i == emphasised && words.size > 1 -> 1.55f
            length >= 11 -> 0.74f
            length >= 9 -> 0.86f
            else -> 1f
        }
    }
}

@Composable
private fun ColumnScope.PosterText(
    lines: List<LyricLine>,
    clock: PosterClock,
    title: String,
    artist: String,
    baseSize: TextUnit,
    smallTitle: TextUnit,
    artistSize: TextUnit,
    gap: Dp,
    push: () -> Offset,
    visualTransform: GraphicsLayerScope.() -> Unit,
    onLyricsDragProgress: (Float) -> Unit,
    onLyricsDragEnd: (Boolean) -> Unit,
) {
    val ink = Color.White
    val inkSoft = Color.White.copy(alpha = 0.72f)
    val haptics = LocalHapticFeedback.current
    val currentDragProgress by rememberUpdatedState(onLyricsDragProgress)
    val currentDragEnd by rememberUpdatedState(onLyricsDragEnd)
    val hasLyrics = lines.isNotEmpty()
    val found = remember { Animatable(if (hasLyrics) 1f else 0f) }
    LaunchedEffect(hasLyrics) {
        found.animateTo(
            if (hasLyrics) 1f else 0f,
            tween(820, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)),
        )
    }
    val titleShown by remember { derivedStateOf { found.value < 0.999f } }
    val places = remember { arrayOfNulls<LayoutCoordinates>(3) }

    // Keep the vertical scroll gesture detector on an un-transformed container so
    // pointer deltas stay in stable screen coordinates during interactive expansion.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .then(
                if (!hasLyrics) Modifier else Modifier.pointerInput(hasLyrics) {
                    val slop = viewConfiguration.touchSlop
                    val dragSpanPx = 170.dp.toPx().coerceAtLeast(1f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
                        var travel = Offset.Zero
                        var locked = false
                        var direction = 0f
                        var lastProgress = 0f
                        var lastStep = 0f
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (locked) {
                                        currentDragEnd(lastProgress > 0.14f || lastStep > 6f)
                                    }
                                    return@awaitEachGesture
                                }
                                val delta = change.positionChange()
                                travel += delta
                                if (!locked) {
                                    if (travel.getDistance() < slop) continue
                                    if (abs(travel.y) <= abs(travel.x) * 1.1f) {
                                        // Horizontal gesture — leave unconsumed for track skip.
                                        return@awaitEachGesture
                                    }
                                    locked = true
                                    direction = if (travel.y < 0f) -1f else 1f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                change.consume()
                                val signedTotal = (travel.y * direction).coerceAtLeast(0f)
                                lastStep = delta.y * direction
                                lastProgress = (signedTotal / dragSpanPx).coerceIn(0f, 1f)
                                currentDragProgress(lastProgress)
                            }
                            if (locked) {
                                currentDragEnd(lastProgress > 0.35f)
                            }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        }
                    }
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    visualTransform()
                    val o = push()
                    translationX += o.x
                    translationY += o.y
                }
                .onPlaced { places[0] = it },
        ) {
            if (hasLyrics) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val f = found.value
                            if (f < 0.999f) alpha = ((f - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        },
                ) {
                    PosterExpressiveLyrics(
                        lines = lines,
                        clock = clock,
                        color = ink,
                        baseSize = baseSize,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (titleShown) {
                Box(
                    modifier = Modifier
                        .onPlaced { places[1] = it }
                        .graphicsLayer {
                            val f = found.value
                            val column = places[0]
                            val from = places[1]
                            val to = places[2]
                            if (f > 0.0005f && column != null && from != null && to != null &&
                                column.isAttached && from.isAttached && to.isAttached
                            ) {
                                val a = column.localPositionOf(from, Offset.Zero)
                                val b = column.localPositionOf(to, Offset.Zero)
                                translationX = (b.x - a.x) * f
                                translationY = (b.y - a.y) * f
                            }
                            val s = 1f + (smallTitle.value / baseSize.value - 1f) * f
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0f, 0f)
                            alpha = 1f - ((f - 0.6f) / 0.35f).coerceIn(0f, 1f)
                        },
                ) {
                    ExpressiveTitle(text = title, baseSize = baseSize, color = ink)
                }
            }
        }
    }
    Spacer(Modifier.height(gap))
    if (artist.isNotBlank()) {
        CreditLine(
            artist,
            color = inkSoft,
            style = posterType(artistSize, FontWeight.SemiBold),
            modifier = Modifier.graphicsLayer(visualTransform),
        )
    }
    Spacer(Modifier.height(3.dp))
    CreditLine(
        title,
        color = inkSoft,
        style = posterType(smallTitle, FontWeight.Bold),
        modifier = Modifier
            .onPlaced { places[2] = it }
            .graphicsLayer {
                visualTransform()
                alpha *= ((found.value - 0.6f) / 0.4f).coerceIn(0f, 1f)
            },
    )
}

@Composable
private fun CreditLine(text: String, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    val rtl = remember(text) { isRtlText(text) }
    var fullWidth by remember { mutableIntStateOf(0) }
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Text(
            text = text,
            color = color,
            style = style,
            maxLines = 1,
            softWrap = false,
            onTextLayout = { fullWidth = it.size.width },
            modifier = modifier
                .graphicsLayer {
                    compositingStrategy = if (fullWidth > size.width + 0.5f) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                }
                .drawWithCache {
                    val fade = if (rtl) {
                        Brush.horizontalGradient(0f to Color.Transparent, 0.18f to Color.Black)
                    } else {
                        Brush.horizontalGradient(0.82f to Color.Black, 1f to Color.Transparent)
                    }
                    onDrawWithContent {
                        drawContent()
                        if (fullWidth > size.width + 0.5f) {
                            drawRect(brush = fade, blendMode = BlendMode.DstIn)
                        }
                    }
                }
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 2500,
                    repeatDelayMillis = 2500,
                    velocity = 26.dp,
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpressiveTitle(
    text: String,
    baseSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val words = remember(text) { text.split(' ').filter { it.isNotBlank() } }
    val scales = remember(words) { wordScales(words) }
    val rtl = remember(text) { isRtlText(text) }
    val enter = remember(text) { Animatable(0f) }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val fontFamilyResolver = LocalFontFamilyResolver.current
        val layoutDirection = LocalLayoutDirection.current
        val maxWidth = constraints.maxWidth
        val maxHeight = constraints.maxHeight
        val fitKey = TitleFitKey(text, baseSize, maxWidth, maxHeight, density.density, density.fontScale)
        val fit = remember(text) { mutableStateOf<TextUnit?>(TitleFits.get(fitKey)) }
        LaunchedEffect(fitKey) {
            fit.value = TitleFits.get(fitKey) ?: withContext(Dispatchers.Default) {
                fitTitle(
                    TextMeasurer(fontFamilyResolver, density, layoutDirection, 16),
                    words,
                    scales,
                    text.length,
                    baseSize,
                    maxWidth,
                    maxHeight,
                    density,
                )
            }.also { TitleFits.put(fitKey, it) }
        }
        val fitted = fit.value ?: return@BoxWithConstraints
        LaunchedEffect(text) { enter.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 180f)) }
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(fitted.value.dp * TitleSpacing),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                words.forEachIndexed { index, word ->
                    Text(
                        text = word,
                        color = color,
                        style = titleWordStyle(fitted, scales[index]),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            val d = index * 0.09f
                            val p = ((enter.value - d) / (1f - d).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
                            translationY = (1f - p) * 30.dp.toPx()
                            alpha = p
                        },
                    )
                }
            }
        }
    }
}

private data class TitleFitKey(
    val text: String,
    val baseSize: TextUnit,
    val maxWidth: Int,
    val maxHeight: Int,
    val density: Float,
    val fontScale: Float,
)

private val TitleFits = android.util.LruCache<TitleFitKey, TextUnit>(48)

private fun titleWordStyle(size: TextUnit, scale: Float) =
    posterType(size * scale, if (scale > 1f) FontWeight.Black else FontWeight.Bold)

private fun fitTitle(
    measurer: TextMeasurer,
    words: List<String>,
    scales: FloatArray,
    length: Int,
    baseSize: TextUnit,
    maxWidth: Int,
    maxHeight: Int,
    density: Density,
): TextUnit {
    var size = baseSize * sqrt((14f / length.coerceAtLeast(1)).coerceIn(0.52f, 1f))
    repeat(8) {
        if (titleFits(measurer, words, scales, size, maxWidth, maxHeight, density)) return size
        size *= 0.9f
    }
    return size
}

private fun titleFits(
    measurer: TextMeasurer,
    words: List<String>,
    scales: FloatArray,
    size: TextUnit,
    maxWidth: Int,
    maxHeight: Int,
    density: Density,
): Boolean {
    val spacing = with(density) { (size.value * TitleSpacing).dp.toPx() }
    var rowWidth = 0f
    var rowHeight = 0f
    var total = 0f
    words.forEachIndexed { i, word ->
        val layout = measurer.measure(word, titleWordStyle(size, scales[i]), maxLines = 1, softWrap = false, constraints = Constraints())
        val w = layout.size.width.toFloat()
        if (w > maxWidth) return false
        if (rowWidth > 0f && rowWidth + spacing + w > maxWidth) {
            total += rowHeight
            rowWidth = 0f
            rowHeight = 0f
        }
        rowWidth += (if (rowWidth > 0f) spacing else 0f) + w
        rowHeight = max(rowHeight, layout.size.height.toFloat())
    }
    return total + rowHeight <= maxHeight
}

// ---- Expressive Lyrics + Interlude Dots (1:1 Mochy-Music) --------------------------------------

private class TimedWord(val text: String, val startMs: Long, val endMs: Long) {
    val sungLength: Float = sungLengthOf(text)
}

private fun sungLengthOf(text: String): Float {
    var total = 0f
    for (c in text) {
        val cp = c.code
        total += when {
            cp in 0x3040..0x30FF || cp in 0x4E00..0x9FFF || cp in 0xAC00..0xD7AF -> 2.4f
            c.isLetterOrDigit() -> 1f
            else -> 0.25f
        }
    }
    return total.coerceAtLeast(1f)
}

private fun splitsIntoLetters(text: String): Boolean {
    for (c in text) {
        val cp = c.code
        // Joined / RTL scripts (Arabic, Syriac, Thaana, Devanagari/Indic combining) stay whole words.
        if (cp in 0x0590..0x08FF || cp in 0x0900..0x0DFF || cp in 0xFB1D..0xFEFF) return false
    }
    return true
}

private fun timedWordsOf(line: LyricLine, nextStartMs: Long?): List<TimedWord> {
    if (line.words.isNotEmpty()) {
        return line.words.filter { it.text.isNotBlank() }.map {
            TimedWord(it.text.trim(), it.startMs, it.endMs.coerceAtLeast(it.startMs + 60L))
        }
    }
    val words = line.text.split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    val lineEnd = (line.sungUntilMs ?: nextStartMs ?: (line.timeMs + 4_000L)).coerceAtLeast(line.timeMs + 600L)
    val singing = ((lineEnd - line.timeMs) * 0.86f).coerceAtMost(words.size * 900f)
    val weights = words.map { it.length + 1.5f }
    val total = weights.sum()
    var cursor = line.timeMs.toFloat()
    return words.mapIndexed { i, word ->
        val length = singing * weights[i] / total
        TimedWord(word, cursor.toLong(), (cursor + length).toLong()).also { cursor += length }
    }
}

private enum class LineSide { LEFT, CENTER, RIGHT }

private fun sideOf(line: LyricLine, duet: Boolean, rtl: Boolean): LineSide {
    val answering = duet && line.alignment == LyricAlignment.End
    return if (answering != rtl) LineSide.RIGHT else LineSide.LEFT
}

private fun readsRightToLeft(lines: List<LyricLine>): Boolean =
    lines.count { isRtlText(it.text) } * 2 > lines.size

private class WordCell(
    val word: TimedWord,
    val letters: Array<TextLayoutResult>,
    val letterX: FloatArray,
    val width: Float,
    val height: Float,
    val baseline: Float,
    val rest: Float,
    val sizePx: Float,
    val row: Int,
    val charStart: Int,
    val bleed: Float,
    val rtl: Boolean,
) {
    val lift = FloatArray(letters.size)
    val zoom = FloatArray(letters.size)
    val glow = FloatArray(letters.size)
}

private enum class WordStage { Waiting, Live, Done }

private fun letterBounds(word: String, graphemes: BreakIterator): IntArray {
    if (word.isEmpty() || !splitsIntoLetters(word)) return intArrayOf(0, word.length)
    graphemes.setText(word)
    val bounds = ArrayList<Int>(word.length + 1)
    var at = graphemes.first()
    while (at != BreakIterator.DONE) {
        bounds += at
        at = graphemes.next()
    }
    return bounds.toIntArray()
}

private fun visualOrder(words: List<TimedWord>, rows: IntArray): IntArray {
    val order = IntArray(words.size) { it }
    val joined = words.joinToString(" ") { it.text }
    if (!Bidi.requiresBidi(joined.toCharArray(), 0, joined.length)) return order
    val bidi = Bidi(joined, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT)
    val levels = ByteArray(words.size)
    var offset = 0
    words.forEachIndexed { i, w ->
        levels[i] = bidi.getLevelAt(offset).toByte()
        offset += w.text.length + 1
    }
    val boxed = Array<Any>(words.size) { it }
    var start = 0
    while (start < words.size) {
        var end = start
        while (end < words.size && rows[end] == rows[start]) end++
        Bidi.reorderVisually(levels, start, boxed, start, end - start)
        start = end
    }
    return IntArray(words.size) { boxed[it] as Int }
}

private class LineCells(
    val words: List<WordCell>,
    val spacePx: Float,
    val maxWidth: Float,
    val side: LineSide,
    val visual: IntArray = IntArray(words.size) { it },
) {
    val chars = words.sumOf { it.letters.size }
    val x = FloatArray(words.size)
    val y = FloatArray(words.size)
    val scale = FloatArray(words.size)
    var totalHeight = 0f
        private set
    private var frameT = Long.MIN_VALUE

    private val liveFrom = LongArray(words.size)
    private val liveUntil = LongArray(words.size)

    init {
        var settled = Long.MIN_VALUE
        words.forEachIndexed { i, cell ->
            val w = cell.word
            settled = max(settled, max(w.startMs, w.endMs))
            liveFrom[i] = w.startMs
            liveUntil[i] = maxOf(settled, w.endMs + ActiveFadeMs.toLong(), w.startMs + growSpanOf(w).toLong()) + 1L
        }
    }

    fun stageAt(index: Int, t: Long): WordStage = when {
        t < liveFrom[index] -> WordStage.Waiting
        t >= liveUntil[index] -> WordStage.Done
        else -> WordStage.Live
    }

    fun drawTimeOf(index: Int, stage: WordStage, t: Long): Long = when (stage) {
        WordStage.Waiting -> liveFrom[index] - 1L
        WordStage.Done -> liveUntil[index]
        WordStage.Live -> t
    }

    fun frameAt(t: Long) {
        if (t == frameT) return
        frameT = t
        var i = 0
        var rowTop = 0f
        var bottom = 0f
        while (i < words.size) {
            val row = words[i].row
            var j = i
            var baseline = 0f
            var height = 0f
            var rowWidth = 0f
            while (j < words.size && words[j].row == row) {
                val w = words[j]
                val s = if (w.rest >= 1f) 1f else w.rest + (1f - w.rest) * grow(w.word, t)
                scale[j] = s
                baseline = max(baseline, w.baseline * s)
                height = max(height, w.height * s)
                rowWidth += w.width * s + (if (j > i) spacePx else 0f)
                j++
            }
            var cx = when (side) {
                LineSide.LEFT -> 0f
                LineSide.CENTER -> (maxWidth - rowWidth) / 2f
                LineSide.RIGHT -> maxWidth - rowWidth
            }
            for (p in i until j) {
                val k = visual[p]
                val w = words[k]
                x[k] = cx
                y[k] = rowTop + baseline - w.baseline * scale[k]
                cx += w.width * scale[k] + spacePx
            }
            bottom = rowTop + height
            rowTop += height * 0.98f
            i = j
        }
        totalHeight = bottom
    }

    fun headAt(t: Long): Float {
        for (w in words) {
            val n = w.letters.size
            if (t < w.word.startMs) return w.charStart.toFloat()
            if (t < w.word.endMs) {
                val span = (w.word.endMs - w.word.startMs).coerceAtLeast(1L)
                return w.charStart + n * ((t - w.word.startMs).toFloat() / span)
            }
        }
        return chars.toFloat()
    }
}

private fun grow(word: TimedWord, t: Long): Float = smootherstep((t - word.startMs) / growSpanOf(word))

private fun growSpanOf(word: TimedWord): Float = max(520f, (word.endMs - word.startMs) * 0.75f)

private fun smoothstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun smootherstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

private fun easeOutCubic(x: Float): Float {
    val u = 1f - x.coerceIn(0f, 1f)
    return 1f - u * u * u
}

private fun measureLine(
    measurer: TextMeasurer,
    line: LyricLine,
    nextStartMs: Long?,
    maxWidth: Float,
    maxHeight: Float,
    basePx: Float,
    density: Density,
    color: Color,
    side: LineSide,
): LineCells {
    val words = timedWordsOf(line, nextStartMs)
    if (words.isEmpty()) return LineCells(emptyList(), 0f, maxWidth, side)

    val scales = wordScales(words.map { it.text })
    fun style(i: Int, base: Float) = posterType(with(density) { (base * scales[i]).toSp() }, FontWeight.Bold).copy(color = color)
    var base = basePx
    var attempt = 0
    while (true) {
        val wholes = words.mapIndexed { i, w ->
            measurer.measure(w.text, style(i, base), maxLines = 1, softWrap = false, constraints = Constraints())
        }
        val space = base * 0.26f
        val rows = IntArray(words.size)
        var x = 0f
        var row = 0
        var rowHeight = 0f
        var total = 0f
        var widest = 0f
        wholes.forEachIndexed { i, layout ->
            val ww = layout.size.width.toFloat()
            if (x > 0f && x + ww > maxWidth) {
                total += rowHeight * 0.98f
                rowHeight = 0f
                x = 0f
                row++
            }
            rows[i] = row
            x += ww + space
            rowHeight = max(rowHeight, layout.size.height.toFloat())
            widest = max(widest, ww)
        }
        total += rowHeight
        if ((widest <= maxWidth && total <= maxHeight) || attempt >= 10) {
            var charStart = 0
            val graphemes = BreakIterator.getCharacterInstance()
            val cells = words.mapIndexed { i, w ->
                val whole = wholes[i]
                val st = style(i, base)
                val bounds = letterBounds(w.text, graphemes)
                val pieces = bounds.size - 1
                val letters = if (pieces == 1) arrayOf(whole) else Array(pieces) { k ->
                    measurer.measure(
                        w.text.substring(bounds[k], bounds[k + 1]),
                        st,
                        maxLines = 1,
                        softWrap = false,
                        constraints = Constraints(),
                    )
                }
                val letterX = if (pieces == 1) FloatArray(1) else FloatArray(pieces) { k ->
                    whole.getHorizontalPosition(bounds[k], usePrimaryDirection = true)
                }
                val sizePx = base * scales[i]
                WordCell(
                    word = w,
                    letters = letters,
                    letterX = letterX,
                    width = whole.size.width.toFloat(),
                    height = whole.size.height.toFloat(),
                    baseline = whole.firstBaseline,
                    rest = if (scales[i] > 1f) 1f / scales[i] else 1f,
                    sizePx = sizePx,
                    row = rows[i],
                    charStart = charStart,
                    bleed = sizePx * 0.45f + with(density) { 14.dp.toPx() },
                    rtl = pieces == 1 && isRtlText(w.text),
                ).also { charStart += pieces }
            }
            return LineCells(cells, space, maxWidth, side, visualOrder(words, rows))
        }
        base *= 0.88f
        attempt++
    }
}

private fun enterTimes(lines: List<LyricLine>): LongArray = LongArray(lines.size) { i ->
    val start = lines[i].timeMs
    if (i == 0) (if (start < MinInterludeGapMs) 0L else start - EnterLeadMs)
    else (start - EnterLeadMs).coerceAtLeast(lines[i - 1].timeMs)
}

private class PosterInterlude(val startMs: Long, val endMs: Long, val afterIndex: Int, val side: LineSide)

private fun interludesOf(
    lines: List<LyricLine>,
    ends: LongArray,
    enterAts: LongArray,
    duet: Boolean,
    rtl: Boolean,
): List<PosterInterlude> {
    if (lines.isEmpty()) return emptyList()
    val gaps = ArrayList<PosterInterlude>()
    if (lines[0].timeMs >= MinInterludeGapMs) {
        gaps += PosterInterlude(300L, enterAts[0], -1, sideOf(lines[0], duet, rtl))
    }
    for (i in 0 until lines.lastIndex) {
        val next = i + 1
        if (lines[next].timeMs - ends[i] >= MinInterludeGapMs) {
            val start = ends[i] + GapExitDelayMs + 250L
            if (enterAts[next] - start > 1_500L) {
                gaps += PosterInterlude(start, enterAts[next], i, sideOf(lines[next], duet, rtl))
            }
        }
    }
    return gaps
}

private fun lastAtOrBefore(times: LongArray, t: Long): Int {
    var lo = 0
    var hi = times.lastIndex
    var found = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (times[mid] <= t) {
            found = mid
            lo = mid + 1
        } else hi = mid - 1
    }
    return found
}

private class PosterLineCache {
    private val measured = LinkedHashMap<Int, LineCells>()
    private val landed = mutableIntStateOf(0)

    fun has(index: Int): Boolean = index in measured

    fun cellsFor(index: Int): LineCells? {
        landed.intValue
        return measured[index]
    }

    fun put(index: Int, cells: LineCells, shows: Boolean) {
        measured[index] = cells
        if (shows) landed.intValue++
    }

    fun keepOnly(indices: IntRange) {
        measured.keys.retainAll { it in indices }
    }
}

@Composable
private fun PosterExpressiveLyrics(
    lines: List<LyricLine>,
    clock: PosterClock,
    color: Color,
    baseSize: TextUnit,
    modifier: Modifier = Modifier,
    dimAlpha: Float = 0.32f,
) {
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val layoutDirection = LocalLayoutDirection.current
    val duet = remember(lines) { lines.any { it.alignment == LyricAlignment.End } }
    val rtl = remember(lines) { readsRightToLeft(lines) }
    val enterAts = remember(lines) { enterTimes(lines) }
    val ends = remember(lines) {
        LongArray(lines.size) { i ->
            timedWordsOf(lines[i], lines.getOrNull(i + 1)?.timeMs).lastOrNull()?.endMs ?: lines[i].timeMs
        }
    }
    val interludes = remember(lines, ends, enterAts, duet, rtl) { interludesOf(lines, ends, enterAts, duet, rtl) }
    val overlaps = remember(lines, ends, enterAts) {
        BooleanArray(lines.size) { i -> i < lines.lastIndex && ends[i] - 100L > enterAts[i + 1] }
    }
    val exitAts = remember(lines, ends, enterAts, interludes, overlaps) {
        Array(lines.size) { index ->
            val next = index + 1
            when {
                next !in lines.indices -> null
                interludes.any { it.afterIndex == index } -> (ends[index] + GapExitDelayMs).coerceAtMost(enterAts[next])
                overlaps[index] -> ends[index] + 150L
                else -> (ends[index] - 100L).coerceIn(enterAts[next], max(enterAts[next], lines[next].timeMs))
            }
        }
    }
    val shown by remember(lines, clock) {
        derivedStateOf { lastAtOrBefore(enterAts, clock.positionMs) }
    }
    val first by remember(lines, clock, exitAts) {
        derivedStateOf {
            val t = clock.positionMs
            val top = lastAtOrBefore(enterAts, t)
            var firstOn = top
            var j = top - 1
            while (j >= 0 && top - j <= 3) {
                val exit = exitAts[j] ?: break
                val gone = t >= exit + ExitMs + 12 * ExitStaggerMs + 120L
                if (!gone) firstOn = j else if (!overlaps[j]) break
                j--
            }
            firstOn
        }
    }
    val gap by remember(interludes, clock) {
        derivedStateOf {
            val t = clock.positionMs
            interludes.firstOrNull { t >= it.startMs - 150L && t < it.endMs + 700L }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = (if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else widthPx).coerceAtLeast(1f)
        val basePx = with(density) { baseSize.toPx() }
        val stackGapPx = basePx * 0.28f
        val cache = remember(lines, widthPx, heightPx, basePx, color) { PosterLineCache() }

        suspend fun measure(index: Int): LineCells = withContext(Dispatchers.Default) {
            val shared = overlaps[index] || (index > 0 && overlaps[index - 1])
            val budget = if (shared) (heightPx * 0.94f - stackGapPx) / 2f else heightPx * 0.94f
            measureLine(
                TextMeasurer(fontFamilyResolver, density, layoutDirection, 128),
                lines[index],
                lines.getOrNull(index + 1)?.timeMs,
                widthPx,
                budget,
                basePx,
                density,
                color,
                sideOf(lines[index], duet, rtl),
            )
        }

        LaunchedEffect(shown, cache) {
            withFrameMillis { }
            cache.keepOnly((first - 1)..(shown + 1))
            val next = shown + 1
            if (next in lines.indices && !cache.has(next)) {
                cache.put(next, measure(next), shows = false)
            }
        }

        gap?.let { interlude ->
            key(interlude.startMs) {
                PosterInterludeRow(interlude, clock, baseSize)
            }
        }

        if (shown in lines.indices) {
            val above = ArrayList<LineCells>()
            val aboveExits = ArrayList<Long>()
            for (index in first.coerceAtLeast(0)..shown) {
                key(index) {
                    if (!cache.has(index)) {
                        LaunchedEffect(index, cache) { cache.put(index, measure(index), shows = true) }
                    }
                    val cells = cache.cellsFor(index)
                    if (cells != null) {
                        val pushers = above.toList()
                        val pusherExits = aboveExits.toList()
                        PosterLyricLine(
                            cells = cells,
                            enterAt = enterAts[index],
                            exitAt = exitAts[index],
                            clock = clock,
                            color = color,
                            dimAlpha = dimAlpha,
                            offsetY = { t ->
                                var y = 0f
                                for (k in pushers.indices) {
                                    val holder = pushers[k]
                                    holder.frameAt(t)
                                    val hold = 1f - smootherstep((t - pusherExits[k]) / ExitMs)
                                    y += (holder.totalHeight + stackGapPx) * hold
                                }
                                y
                            },
                        )
                        val exit = exitAts[index]
                        if (overlaps[index] && exit != null) {
                            above += cells
                            aboveExits += exit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterInterludeRow(gap: PosterInterlude, clock: PosterClock, baseSize: TextUnit) {
    val visible by remember(gap, clock) {
        derivedStateOf {
            val t = clock.positionMs
            t >= gap.startMs && t < gap.endMs
        }
    }
    val span = (gap.endMs - gap.startMs).coerceAtLeast(1L)
    val fills = remember { Array(3) { mutableFloatStateOf(0f) } }
    val clockMs = remember { mutableLongStateOf(0L) }
    val heightAnim = remember { Animatable(if (visible) 1f else 0f) }
    val pops = remember { Array(3) { Animatable(if (visible) 1f else 0f) } }

    LaunchedEffect(visible) {
        if (visible) {
            launch { heightAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)) }
            pops.forEachIndexed { index, pop ->
                launch {
                    delay(index * 70L)
                    pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
                }
            }
        } else {
            launch { heightAnim.animateTo(0f, tween(520, easing = CubicBezierEasing(0.42f, 0f, 0.16f, 1f))) }
            pops.forEach { pop -> launch { pop.animateTo(0f, tween(260)) } }
        }
    }

    LaunchedEffect(gap.startMs, gap.endMs, visible) {
        if (!visible) return@LaunchedEffect
        var lastPos = Long.MIN_VALUE
        while (true) {
            var pos = 0L
            withFrameMillis { frameMs ->
                clockMs.longValue = frameMs
                pos = clock.positionMs
                val progress = ((pos - gap.startMs).toFloat() / span).coerceIn(0f, 1f)
                for (i in 0 until 3) {
                    val sliceStart = i / 3f
                    fills[i].floatValue = smoothstep((progress - sliceStart) * 3f / 0.55f)
                }
            }
            if (pos == lastPos) delay(120L)
            lastPos = pos
        }
    }

    val scaleVal = (baseSize.value / 30f).coerceIn(1f, 1.55f)
    val originX = when (gap.side) {
        LineSide.LEFT -> 0f
        LineSide.CENTER -> 0.5f
        LineSide.RIGHT -> 1f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scaleVal
                scaleY = scaleVal
                transformOrigin = TransformOrigin(originX, 0f)
                alpha = heightAnim.value.coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = when (gap.side) {
            LineSide.LEFT -> Arrangement.Start
            LineSide.CENTER -> Arrangement.Center
            LineSide.RIGHT -> Arrangement.End
        },
    ) {
        repeat(3) { index ->
            Spacer(
                modifier = Modifier
                    .size(12.dp)
                    .graphicsLayer {
                        val pop = pops[index].value
                        scaleX = pop
                        scaleY = pop
                        alpha = (0.3f + 0.7f * fills[index].floatValue) * pop.coerceIn(0f, 1f)
                        val phase = clockMs.longValue / 2_600f * 2f * PI.toFloat() - index * 0.9f
                        translationY = sin(phase) * 1.8.dp.toPx()
                    }
                    .drawBehind {
                        val fill = fills[index].floatValue
                        drawCircle(Color.White.copy(alpha = 0.75f + 0.25f * fill), size.minDimension / 2f)
                    },
            )
            if (index < 2) Spacer(Modifier.size(7.dp))
        }
    }
}

@Composable
private fun PosterLyricLine(
    cells: LineCells,
    enterAt: Long,
    exitAt: Long?,
    clock: PosterClock,
    color: Color,
    dimAlpha: Float,
    offsetY: (Long) -> Float = { 0f },
) {
    val density = LocalDensity.current
    val blurIn = with(density) { 10.dp.toPx() }
    val blurOut = with(density) { 12.dp.toPx() }
    val dim = color.copy(alpha = color.alpha * dimAlpha)
    val gpuGlow = Build.VERSION.SDK_INT >= 31

    fun enterOf(order: Int, t: Long) = easeOutCubic((t - enterAt - order * EnterStaggerMs) / EnterMs)
    fun exitOf(order: Int, t: Long) = if (exitAt == null) 0f else smoothstep((t - exitAt - order * ExitStaggerMs) / ExitMs)
    fun blurOf(order: Int, t: Long): Float =
        if (!gpuGlow) 0f else (1f - enterOf(order, t)) * blurIn + exitOf(order, t) * blurOut

    fun GraphicsLayerScope.motion(order: Int, t: Long, liftPx: Float, x: Float, y: Float, bleed: Float, mayGlow: Boolean) {
        val e = enterOf(order, t)
        val out = exitOf(order, t)
        translationX = x - bleed
        translationY = y + offsetY(t) - bleed + (1f - e) * liftPx * 0.55f - out * out * liftPx * 0.9f
        alpha = (e * (1f - out)).coerceIn(0f, 1f)
        val zoom = (0.94f + 0.06f * e) * (1f + 0.08f * out)
        scaleX = zoom
        scaleY = zoom
        val pivotX = when (cells.side) {
            LineSide.LEFT -> 0f
            LineSide.CENTER -> cells.maxWidth / 2f
            LineSide.RIGHT -> cells.maxWidth
        }
        transformOrigin = TransformOrigin(
            (pivotX - (x - bleed)) / size.width.coerceAtLeast(1f),
            (cells.totalHeight / 2f - (y - bleed)) / size.height.coerceAtLeast(1f),
        )
        val blurred = blurOf(order, t) > BlurShownPx
        compositingStrategy = if (blurred || (!mayGlow && alpha > 0.95f)) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
    }

    cells.words.forEachIndexed { w, cell ->
        key(w) {
            val stage = remember(cells, w, clock) { derivedStateOf { cells.stageAt(w, clock.positionMs) } }
            val blurring = remember(cells, w, clock) { derivedStateOf { blurOf(w, clock.positionMs) > BlurShownPx } }
            val glowLayer = if (gpuGlow) rememberGraphicsLayer() else null
            val blurLayer = if (gpuGlow) rememberGraphicsLayer() else null
            Spacer(
                modifier = Modifier
                    .layout { measurable, _ ->
                        val p = measurable.measure(
                            Constraints.fixed(
                                (cell.width + cell.bleed * 2f).roundToInt().coerceAtLeast(1),
                                (cell.height + cell.bleed * 2f).roundToInt().coerceAtLeast(1),
                            ),
                        )
                        layout(0, 0) {
                            p.placeWithLayer(0, 0) {
                                val t = clock.positionMs
                                cells.frameAt(t)
                                motion(w, t, cell.sizePx, cells.x[w], cells.y[w], cell.bleed, mayGlow = stage.value == WordStage.Live)
                            }
                        }
                    }
                    .drawBehind {
                        val now = stage.value
                        val moving = blurring.value
                        val tClock = if (now == WordStage.Live || moving) clock.positionMs else 0L
                        val t = cells.drawTimeOf(w, now, tClock)
                        cells.frameAt(t)
                        if (moving && blurLayer != null) {
                            drawBlurredWord(blurLayer, blurOf(w, tClock)) {
                                drawPosterWord(cell, cells.scale[w], cells.headAt(t), t, color, dim, glowLayer)
                            }
                        } else {
                            drawPosterWord(cell, cells.scale[w], cells.headAt(t), t, color, dim, glowLayer)
                        }
                    },
            )
        }
    }
}

private fun DrawScope.drawBlurredWord(layer: GraphicsLayer, radius: Float, content: DrawScope.() -> Unit) {
    val res = if (radius >= 12f) 0.5f else 1f
    layer.renderEffect = BlurEffectCache.element(radius * res)
    val box = IntSize(
        (size.width * res).roundToInt().coerceAtLeast(1),
        (size.height * res).roundToInt().coerceAtLeast(1),
    )
    layer.record(box) { scale(res, res, pivot = Offset.Zero) { content() } }
    scale(1f / res, 1f / res, pivot = Offset.Zero) { drawLayer(layer) }
}

private enum class LetterPass { Plain, Shadowed, Glow }

private fun DrawScope.drawPosterWord(
    cell: WordCell,
    scale: Float,
    head: Float,
    t: Long,
    color: Color,
    dim: Color,
    glowLayer: GraphicsLayer?,
) {
    val word = cell.word
    val n = cell.letters.size
    if (n == 0) return
    val k = (head - cell.charStart).coerceIn(0f, n.toFloat())
    val through = k / n
    val wordRise = smootherstep(through / 0.85f)
    val soft = cell.width / n * 1.15f
    val frontAtHead = cell.width * through
    val front = frontAtHead + soft * through
    val litFrom = front - soft
    val span = (word.endMs - word.startMs).coerceAtLeast(1L).toFloat()
    val hold = smoothstep((span / word.sungLength - 140f) / 200f)
    val within = ((t - word.startMs) / span).coerceIn(0f, 1f)
    val swellEnvelope = hold * smootherstep(within / 0.2f) * smootherstep((1f - within) / 0.12f)
    val active = smootherstep(through / 0.15f) * (1f - smootherstep((t - word.endMs) / ActiveFadeMs))

    var glowing = false
    for (i in 0 until n) {
        val lx = cell.letterX[i]
        val lw = cell.letters[i].size.width.toFloat()
        val c = i.toFloat()
        val letterRise = if (k >= n) 1f else smootherstep((k - c + RiseLeadChars) / RiseSpanChars)
        val rise = wordRise + (letterRise - wordRise) * RiseShare
        val d = k - (c + 0.5f)
        val wave = smootherstep((d + 1.6f) / 1.6f) * (1f - smootherstep(d / 3.2f)) * active
        val swell = swellEnvelope * smootherstep((k - c + 0.35f) / 1.4f)
        cell.lift[i] = (rise * 0.07f + wave * 0.025f + swell * 0.02f) * cell.sizePx
        cell.zoom[i] = 1f + wave * 0.035f + swell * 0.07f
        val lit = ((front - (lx + lw / 2f)) / soft).coerceIn(0f, 1f)
        val since = k - (c + 0.5f)
        val trail = if (since <= 0f) 1f else 1f - smootherstep(since / GlowTrailChars)
        val g = if (lx >= front) 0f else (active * lit * (GlowRest + (1f - GlowRest) * trail) + swell * 0.6f).coerceIn(0f, 1f)
        cell.glow[i] = if (g > GlowCutoff) g else 0f
        if (g > GlowCutoff) glowing = true
    }
    if (glowing && glowLayer != null) {
        glowLayer.renderEffect = BlurEffectCache.element(cell.sizePx * GlowSoftness * GlowRes)
        val half = IntSize(
            (size.width * GlowRes).roundToInt().coerceAtLeast(1),
            (size.height * GlowRes).roundToInt().coerceAtLeast(1),
        )
        glowLayer.record(half) {
            scale(GlowRes, GlowRes, pivot = Offset.Zero) {
                drawPosterLetters(cell, scale, litFrom, front, color, dim, LetterPass.Glow)
            }
        }
        scale(1f / GlowRes, 1f / GlowRes, pivot = Offset.Zero) { drawLayer(glowLayer) }
    }
    drawPosterLetters(cell, scale, litFrom, front, color, dim, if (glowLayer == null) LetterPass.Shadowed else LetterPass.Plain)
}

private fun DrawScope.drawPosterLetters(
    cell: WordCell,
    scale: Float,
    litFrom: Float,
    front: Float,
    color: Color,
    dim: Color,
    pass: LetterPass,
) {
    withTransform({
        translate(cell.bleed, cell.bleed)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        for (i in cell.letters.indices) {
            val glow = cell.glow[i]
            if (pass == LetterPass.Glow && glow == 0f) continue
            val layout = cell.letters[i]
            val lx = cell.letterX[i]
            val lw = layout.size.width.toFloat()
            val lh = layout.size.height.toFloat()
            val zoom = cell.zoom[i]
            val shadow = if (pass == LetterPass.Shadowed && glow > 0f) {
                Shadow(color.copy(alpha = GlowAlpha * glow), Offset.Zero, cell.sizePx * GlowSoftness)
            } else Shadow.None
            withTransform({
                translate(lx, -cell.lift[i])
                scale(zoom, zoom, pivot = Offset(lw / 2f, lh * 0.85f))
            }) {
                when {
                    lx + lw <= litFrom -> drawText(
                        layout,
                        color = if (pass == LetterPass.Glow) color.copy(alpha = GlowAlpha * glow) else color,
                        shadow = shadow,
                    )
                    lx >= front -> drawText(layout, color = dim, shadow = Shadow.None)
                    else -> {
                        val litX = if (cell.rtl) cell.width - litFrom - lx else litFrom - lx
                        val frontX = if (cell.rtl) cell.width - front - lx else front - lx
                        drawText(
                            layout,
                            brush = Brush.horizontalGradient(0f to color, 1f to dim, startX = litX, endX = frontX),
                            alpha = if (pass == LetterPass.Glow) GlowAlpha * glow else Float.NaN,
                            shadow = shadow,
                        )
                    }
                }
            }
        }
    }
}

// ---- TurntablePills (1:1 Mochy-Music 4 vertical control pills) ---------------------------------

@Composable
private fun PosterPills(
    isPlaying: Boolean,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    horizontal: Boolean,
    modifier: Modifier = Modifier,
) {
    val content: @Composable () -> Unit = {
        PosterPill(onClick = onToggleLike) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (isLiked) Color.White else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
        }
        PosterPill(onClick = onPrevious) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        PosterPill(onClick = onPlayPause) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        PosterPill(onClick = onNext) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
    if (horizontal) {
        Row(horizontalArrangement = Arrangement.spacedBy(TurntablePillGap), modifier = modifier) { content() }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(TurntablePillGap), modifier = modifier) { content() }
    }
}

@Composable
private fun PosterPill(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 720f),
        label = "posterPillPress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(TurntablePillWidth, TurntablePillHeight)
            .clip(RoundedCornerShape(50))
            .background(PillFill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
    ) {
        content()
    }
}

// ---- Embedded Full Lyrics Overlay (Default Player SyncedLyricsPanel) ---------------------------

@Composable
private fun PosterFullLyricsOverlay(
    song: Song,
    lyrics: List<LyricLine>,
    position: PlaybackPosition,
    isPlaying: Boolean,
    isLiked: Boolean,
    reveal: () -> Float,
    centerFocus: Boolean,
    insetTop: Dp,
    insetBottom: Dp,
    insetEnd: Dp,
    onSeekMs: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onDragProgress: (Float) -> Unit,
    onDragEnd: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentDragProgress by rememberUpdatedState(onDragProgress)
    val currentDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnClose by rememberUpdatedState(onClose)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = reveal()
                    alpha = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    translationY = (1f - p) * 44.dp.toPx()
                    val s = 0.96f + 0.04f * p
                    scaleX = s
                    scaleY = s
                },
        ) {
            // Compact song header (tap or swipe down via hit strip to return to Poster)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = insetTop + 14.dp,
                        start = 24.dp,
                        end = 22.dp + insetEnd + PosterChevronSize + 14.dp,
                        bottom = 8.dp,
                    ),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                ) {
                    if (!song.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = Color.White.copy(alpha = 0.96f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 2500,
                            repeatDelayMillis = 2500,
                            velocity = 26.dp,
                        ),
                    )
                    if (song.artist.isNotBlank()) {
                        Text(
                            text = song.artist,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 2500,
                                repeatDelayMillis = 2500,
                                velocity = 26.dp,
                            ),
                        )
                    }
                }
            }

            // Full lyrics using the default player's exact LyricsPanel & animations
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                SyncedLyricsPanel(
                    lines = lyrics,
                    trackKey = song.videoId,
                    position = position,
                    looking = false,
                    isPlaying = isPlaying && position.advancing,
                    onSeekToLine = onSeekMs,
                    centerFocus = centerFocus,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 30.dp),
                )
            }

            // Compact bottom playback bar keeping Poster's pill aesthetic
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = insetBottom + 18.dp, start = 22.dp, end = 22.dp + insetEnd),
            ) {
                PosterPills(
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    onToggleLike = onToggleLike,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    horizontal = true,
                )
            }
        }

        // Un-transformed swipe-down hit strip over the top song header so dragging down
        // tracks 1:1 with the finger and smoothly collapses back to the Poster view.
        Spacer(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(end = 22.dp + insetEnd + PosterChevronSize + 8.dp)
                .height(insetTop + 72.dp)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    val dragSpanPx = 170.dp.toPx().coerceAtLeast(1f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                        var travel = Offset.Zero
                        var draggingDown = false
                        var lastProgress = 1f
                        var lastStepDown = 0f
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (draggingDown) {
                                    val keepOpen = lastProgress > 0.78f && lastStepDown <= 5f
                                    currentDragEnd(keepOpen)
                                } else if (travel.getDistance() < slop) {
                                    currentOnClose()
                                }
                                return@awaitEachGesture
                            }
                            val delta = change.positionChange()
                            travel += delta
                            if (!draggingDown) {
                                if (travel.getDistance() < slop) continue
                                if (travel.y <= 0f || abs(travel.y) <= abs(travel.x) * 1.1f) {
                                    return@awaitEachGesture
                                }
                                draggingDown = true
                            }
                            change.consume()
                            lastStepDown = delta.y
                            lastProgress = (1f - (travel.y / dragSpanPx)).coerceIn(0f, 1f)
                            currentDragProgress(lastProgress)
                        }
                        if (draggingDown) {
                            currentDragEnd(lastProgress > 0.5f)
                        }
                    }
                },
        )
    }
}

// ---- Top-right StyleMenu Chevron & Actions -----------------------------------------------------

@OptIn(ExperimentalHazeApi::class)
private fun Modifier.posterGlassCircle(
    hazeState: HazeState,
    reduceDynamicBlur: Boolean,
    active: Boolean = false,
): Modifier {
    val flatColor = if (active) Color.White.copy(alpha = 0.30f) else MenuFrostDark.copy(alpha = 0.56f)
    val glassTints = if (active) {
        listOf(
            HazeTint(MenuFrostDark.copy(alpha = 0.22f)),
            HazeTint(Color.White.copy(alpha = 0.24f)),
        )
    } else {
        listOf(HazeTint(MenuFrostDark.copy(alpha = 0.34f)))
    }
    val rimBrush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (active) 0.52f else 0.38f),
        0.5f to Color.White.copy(alpha = if (active) 0.26f else 0.16f),
        1f to Color.White.copy(alpha = if (active) 0.18f else 0.10f),
    )
    return this
        .clip(CircleShape)
        .then(
            if (reduceDynamicBlur) {
                Modifier.background(flatColor)
            } else {
                Modifier.optimizedHazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = MenuFrostDark,
                        tints = glassTints,
                        blurRadius = 20.dp,
                        noiseFactor = 0f,
                        fallbackTint = HazeTint(flatColor),
                    ),
                ) {
                    inputScale = HazeInputScale.Fixed(0.25f)
                    canDrawArea = { true }
                }
            },
        )
        .border(0.75.dp, rimBrush, CircleShape)
}

@Composable
private fun PosterTopMenu(
    open: Boolean,
    onToggle: () -> Unit,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenAudioPipeline: () -> Unit,
    onOpenSongMenu: () -> Unit,
    hazeState: HazeState,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "posterChevronRot",
    )
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(PosterChevronSize)
                .posterGlassCircle(
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    active = false,
                )
                .clickable(onClick = onToggle),
        ) {
            Icon(
                imageVector = Icons.Rounded.ExpandLess,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(180)) + scaleIn(spring(0.72f, 420f), initialScale = 0.82f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                PosterMenuActionPill(
                    icon = Icons.Rounded.FormatQuote,
                    active = false,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onOpenLyrics,
                )
                PosterMenuActionPill(
                    icon = Icons.Rounded.QueueMusic,
                    active = false,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onOpenQueue,
                )
                PosterMenuActionPill(
                    icon = Icons.Rounded.Shuffle,
                    active = shuffleEnabled,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onToggleShuffle,
                )
                PosterMenuActionPill(
                    icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    active = repeatMode != Player.REPEAT_MODE_OFF,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onCycleRepeat,
                )
                PosterMenuActionPill(
                    icon = Icons.Rounded.Cast,
                    active = false,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onOpenCast,
                )
                PosterMenuActionPill(
                    icon = Icons.Rounded.GraphicEq,
                    active = false,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onOpenAudioPipeline,
                )
                PosterMenuActionPill(
                    icon = Icons.Rounded.MoreHoriz,
                    active = false,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onOpenSongMenu,
                    modifier = Modifier.menuAnchor(),
                )
            }
        }
    }
}

@Composable
private fun PosterMenuActionPill(
    icon: ImageVector,
    active: Boolean,
    hazeState: HazeState,
    reduceDynamicBlur: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(PosterChevronSize)
            .posterGlassCircle(
                hazeState = hazeState,
                reduceDynamicBlur = reduceDynamicBlur,
                active = active,
            )
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (active) 1f else 0.90f),
            modifier = Modifier.size(20.dp),
        )
    }
}

// ---- Appearance Settings Mini Preview Card -----------------------------------------------------

@Composable
fun PosterMiniPreview(
    currentSong: Song?,
    visualizerEnabled: Boolean,
    backgroundStyle: PosterBackgroundStyle,
    modifier: Modifier = Modifier,
) {
    val bgBrush = when (backgroundStyle) {
        PosterBackgroundStyle.COVER_GRADIENT -> Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
        PosterBackgroundStyle.DARK_GRADIENT -> Brush.verticalGradient(listOf(Color(0xFF1F242B), Color(0xFF0A0C10)))
        PosterBackgroundStyle.PURE_BLACK -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
    }
    Box(
        modifier = modifier
            .width(146.dp)
            .height(208.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
    ) {
        // Giant top-left circular cover (matching 1:1 Poster proportions)
        CircleCover(
            url = currentSong?.thumbnailUrl,
            center = Offset(0.13f, 0.06f),
            radius = 1.06f,
            unit = 112.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
        )

        // Curved dotted visualizer arc
        if (visualizerEnabled) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val unitPx = 112.dp.toPx()
                        val c = Offset(0.13f * unitPx, 0.06f * unitPx)
                        val r = 1.06f * unitPx + 5.dp.toPx()
                        val dots = 15
                        for (i in 0 until dots) {
                            val t = i / (dots - 1f)
                            val deg = 96f - t * 62f
                            val rad = deg * (PI.toFloat() / 180f)
                            val dir = Offset(cos(rad), sin(rad))
                            val len = (2.5f + 5.5f * (0.5f + 0.5f * sin(i * 1.15f))).dp.toPx()
                            val p0 = c + dir * r
                            drawLine(
                                color = Color.White.copy(alpha = 0.58f),
                                start = p0,
                                end = p0 + dir * len,
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    },
            )
        }

        // 3 interlude dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, top = 56.dp),
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (i == 0) 0.78f else 0.34f)),
                )
            }
        }

        // Bottom-left credits
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, end = 34.dp, bottom = 10.dp),
        ) {
            Text(
                text = currentSong?.artist ?: "Sachet Tandon",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 7.sp,
                lineHeight = 8.sp,
                maxLines = 1,
            )
            Text(
                text = currentSong?.title ?: "Humsafar",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        // Bottom-right 4 vertical pills
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 10.dp),
        ) {
            repeat(4) {
                Box(
                    Modifier
                        .size(width = 18.dp, height = 12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f)),
                )
            }
        }
    }
}
