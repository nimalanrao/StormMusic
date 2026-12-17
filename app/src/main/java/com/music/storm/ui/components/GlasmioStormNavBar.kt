package com.music.storm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.R
import com.music.storm.data.model.Song
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.player.PlayerDock
import com.music.storm.ui.player.morph.PlayerMorph
import com.music.storm.ui.player.morph.miniArtworkMorphSource
import com.music.storm.ui.player.morph.miniContainerMorphSource
import com.music.storm.ui.player.morph.recordPlayerLayer
import com.music.storm.ui.player.morph.registerMiniControlsNextRect
import com.music.storm.ui.player.morph.registerMiniControlsPlayRect
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.rememberGlassMaterialContext
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.ui.CompactBottomControlSize
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.NavigationBarSurfaceHeight
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Analytical fixed-duration spring easings ported 1:1 from Convx-main (BarMotion.kt / FoldingTabBar.kt).
private class ConvxSpringEasing(private val zeta: Float, private val omegaT: Float = 7.8f) : Easing {
    private val root = sqrt(1f - zeta * zeta)
    private val end = raw(1f)

    private fun raw(t: Float): Float {
        val wd = omegaT * root * t
        return 1f - exp(-zeta * omegaT * t) * (cos(wd) + zeta / root * sin(wd))
    }

    override fun transform(fraction: Float): Float =
        if (fraction >= 1f) 1f else raw(fraction) + (1f - end) * fraction
}

private const val CollapseMorphMs = 460
private const val ExpandMorphMs = 440
// Calm, well-damped navbar fold so the Home circle does not bounce excessively to the left.
private val NavFoldCollapseEasing = ConvxSpringEasing(zeta = 0.92f, omegaT = 7.4f)
private val NavFoldExpandEasing = ConvxSpringEasing(zeta = 0.86f, omegaT = 7.4f)

private val ExpandedMiniHeight = 60.dp
private val ComponentSpacing = 8.dp

/**
 * Scroll connection ported from Convx-main's `FloatingTabBarScrollConnection`:
 * scrolling down collapses the tab bar + docks the mini-player inline between
 * the active tab circle and the Search circle; reaching the top (or tapping
 * the active tab circle) expands it back out.
 */
@Stable
class GlasmioFoldingNavScrollConnection : NestedScrollConnection {
    var isInline by mutableStateOf(false)
        private set

    var enabled by mutableStateOf(true)
    private var accumulatedUpPx = 0f
    private var accumulatedDownPx = 0f

    fun expand() {
        isInline = false
        accumulatedUpPx = 0f
        accumulatedDownPx = 0f
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (!enabled) return Offset.Zero
        // Reached the top edge of the list (unconsumed downward pull / upward scroll remainder).
        if (available.y > 0.5f) {
            isInline = false
            accumulatedUpPx = 0f
            accumulatedDownPx = 0f
            return Offset.Zero
        }
        val dy = consumed.y
        if (abs(dy) <= 0.5f) return Offset.Zero
        if (dy < 0f) {
            // Scrolling down into content -> collapse inline cleanly.
            accumulatedUpPx = 0f
            accumulatedDownPx += -dy
            if (!isInline && accumulatedDownPx > 24f) {
                isInline = true
                accumulatedDownPx = 0f
            }
        } else {
            // Scrolling back up -> expand once clear upward drag occurs.
            accumulatedDownPx = 0f
            accumulatedUpPx += dy
            if (isInline && accumulatedUpPx > 48f) {
                isInline = false
                accumulatedUpPx = 0f
            }
        }
        return Offset.Zero
    }
}

@Composable
fun rememberGlasmioFoldingNavScrollConnection(): GlasmioFoldingNavScrollConnection =
    remember { GlasmioFoldingNavScrollConnection() }

/**
 * Unified Glasmio + Convx Liquid Glass Bottom Navigation Bar & Docked Mini-Player.
 *
 * - Expanded (`fold = 0`): Full-width Glasmio liquid-glass mini-player (`60dp`) stacked `8dp`
 *   above the `64dp` Glasmio 4-tab pill + detached `64dp` Search circle.
 * - Collapsed/inline (`fold = 1`, driven by Convx's analytical springs):
 *   Left `56dp` active-tab glass circle, middle `56dp` docked glass mini-player smoothly
 *   resized into the exact centered gap with `8dp` symmetric spacing on both sides, and
 *   right `56dp` Search glass circle.
 * - Next button smoothly collapses in width and blur-fades out during resize; Play/Pause
 *   features blur-fade + scale on toggle and subtle optical blur-fade across resize.
 */
@Composable
fun GlasmioStormNavBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    scrollConnection: GlasmioFoldingNavScrollConnection,
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    hasOverlayRoute: Boolean = false,
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    dock: PlayerDock? = null,
    pull: MiniPlayerPull? = null,
    animationsActive: Boolean = true,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onActiveTabTap: () -> Unit = {},
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)? = null,
) {
    if (tabs.size < 2) return
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    val isInline = scrollConnection.isInline
    // Damped navbar fold (calm Home/Search shrink with minimal leftward bounce).
    val navFold = remember { Animatable(if (isInline) 1f else 0f) }
    // Tactile physics spring exclusively for the mini-player shrinking/expanding.
    val miniFold = remember { Animatable(if (isInline) 1f else 0f) }
    LaunchedEffect(isInline, reduceAnimation) {
        val target = if (isInline) 1f else 0f
        if (reduceAnimation) {
            navFold.snapTo(target)
            miniFold.snapTo(target)
        } else {
            launch {
                navFold.animateTo(
                    target,
                    if (isInline) {
                        tween(CollapseMorphMs, easing = NavFoldCollapseEasing)
                    } else {
                        tween(ExpandMorphMs, easing = NavFoldExpandEasing)
                    },
                )
            }
            launch {
                miniFold.animateTo(
                    target,
                    if (isInline) {
                        spring(dampingRatio = 0.62f, stiffness = 330f)
                    } else {
                        spring(dampingRatio = 0.72f, stiffness = 360f)
                    },
                )
            }
        }
    }
    // Clamp compactProgress to [0, 1] so GlasmioNavigationBar never whips the Home circle past its resting edge.
    val foldState: State<Float> = remember(navFold) { derivedStateOf { navFold.value.coerceIn(0f, 1f) } }

    val mainItems = remember(tabs) {
        tabs.dropLast(1).mapIndexed { index, tab ->
            GlasmioTabItem(
                key = index,
                label = tab.label,
                symbol = SfSymbol.Vector(tab.icon),
                contentDescription = tab.label,
            )
        }
    }
    val trailingItem = remember(tabs) {
        val lastIdx = tabs.lastIndex
        val tab = tabs[lastIdx]
        GlasmioTabItem(
            key = lastIdx,
            label = tab.label,
            symbol = SfSymbol.Vector(tab.icon),
            contentDescription = tab.label,
        )
    }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .navigationBarsPadding(),
        content = {
            // Child 0: 1:1 Glasmio Navigation Bar + Trailing Search circle
            GlasmioNavigationBarWithTrailingItem(
                items = mainItems,
                trailingItem = trailingItem,
                selectedKey = selectedIndex,
                onSelected = { index ->
                    haptics.play(Haptic.Select)
                    scrollConnection.expand()
                    onTabSelected(index)
                },
                onReselect = {
                    scrollConnection.expand()
                    onActiveTabTap()
                },
                onExpand = {
                    // When inside Settings or another pushed sub-page and tapping the
                    // compact active-tab circle (e.g. Home), navigate straight back to Home
                    // while expanding the navbar.
                    scrollConnection.expand()
                    if (hasOverlayRoute) {
                        haptics.play(Haptic.Select)
                        onActiveTabTap()
                    }
                },
                compactProgress = foldState,
                compactSize = CompactBottomControlSize,
                detachTrailingItem = true,
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )

            // Child 1: Single-node Glasmio Liquid Glass Docked Mini-Player (absent if no song)
            if (song != null) {
                GlasmioDockedMiniPlayer(
                    song = song,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    foldProgress = { miniFold.value },
                    foldVelocity = { miniFold.velocity },
                    animationsActive = animationsActive,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExpand = onExpand,
                    controlsLocked = controlsLocked,
                    onBlockedControl = onBlockedControl,
                    dock = dock,
                    pull = pull,
                    backdrop = backdrop,
                    autoMixArtwork = autoMixArtwork,
                )
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth.coerceAtLeast(1)
        val navBarHeight = NavigationBarSurfaceHeight.roundToPx()
        val inlineCircle = CompactBottomControlSize.roundToPx()
        val compactInset = (navBarHeight - inlineCircle) / 2f
        val expandedMiniH = ExpandedMiniHeight.roundToPx()
        val spacing = ComponentSpacing.roundToPx()

        val navP = navFold.value.coerceIn(0f, 1f)
        val miniP = miniFold.value
        val clampedMiniP = miniP.coerceIn(0f, 1f)
        val overshoot = miniP - clampedMiniP // >0 when shrinking past 1f, <0 when expanding past 0f
        val hasPlayer = measurables.size > 1

        // Exact Convx FoldGeometry math aligned to Glasmio's compactInset:
        // At p = 0: full width, sitting 8dp above the 64dp tab bar.
        // At p = 1: centered between left circle [compactInset .. compactInset + inlineCircle]
        // and right circle [width - compactInset - inlineCircle .. width - compactInset] with 8dp gap on both sides.
        // Allow genuine spring overshoot on mini-player width & height so shrinking feels physical and elastic!
        val sideReservation = (compactInset + inlineCircle + spacing).roundToInt()
        val inlinePlayerWidth = (width - 2 * sideReservation).coerceAtLeast(1)
        val minBounceWidth = (inlinePlayerWidth - 14.dp.roundToPx()).coerceAtLeast(1)
        val playerWidth = lerp(width.toFloat(), inlinePlayerWidth.toFloat(), miniP)
            .roundToInt()
            .coerceIn(minBounceWidth, width)
        // Subtle volume-preserving height breath as the pill compresses & rebounds.
        val heightElasticPx = (overshoot * 14f * density).coerceIn(-2.5.dp.toPx(), 3.dp.toPx())
        val playerHeight = (lerp(expandedMiniH.toFloat(), inlineCircle.toFloat(), clampedMiniP) + heightElasticPx)
            .roundToInt()
            .coerceAtLeast(1)

        val rowY = if (hasPlayer) {
            ((expandedMiniH + spacing) * (1f - navP)).roundToInt().coerceAtLeast(0)
        } else {
            0
        }
        val playerX = ((width - playerWidth) / 2f).roundToInt()
        val settleDipPx = (overshoot * 34f * density).coerceIn(-4.dp.toPx(), 6.dp.toPx())
        val playerY = (lerp(0f, compactInset, clampedMiniP) + settleDipPx).roundToInt().coerceAtLeast(0)

        val navPlaceable = measurables[0].measure(Constraints.fixed(width, navBarHeight))
        val playerPlaceable = if (hasPlayer) {
            measurables[1].measure(Constraints.fixed(playerWidth, playerHeight))
        } else {
            null
        }

        val totalHeight = maxOf(rowY + navBarHeight, if (hasPlayer) playerY + playerHeight else 0)
        layout(width, totalHeight) {
            navPlaceable.placeRelative(0, rowY)
            playerPlaceable?.placeRelative(playerX, playerY)
        }
    }
}

@Composable
private fun GlasmioDockedMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    foldProgress: () -> Float,
    foldVelocity: () -> Float,
    animationsActive: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    backdrop: Backdrop,
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)?,
) {
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val materialContext = rememberGlassMaterialContext(sampleBackdrop = appearance.adaptiveColorScheme)

    val pillShape = remember { Capsule() }
    val artCorner = 8.dp
    val artCornerPx = with(density) { artCorner.toPx() }
    val artworkShape = remember { ContinuousRoundedRectangle(artCorner) }
    val miniInnerShadows = io.github.neoruaa.glasmio.glass.rememberNavigationInnerShadows(
        enabled = appearance.usesRefraction && !reduceDynamicBlur,
        renderScale = 0.5f,
    )
    val miniGlassTint = appearance.resolvedCustomSurfaceTint(baseAlpha = 0.24f)
    val miniBlurRadius = (16.dp * appearance.resolvedBlurStrength).coerceIn(4.dp, 28.dp)

    // Fold-driven extras fraction (1f when expanded -> cleanly 0f when inline on every screen width).
    val extrasFraction = {
        val f = foldProgress().coerceIn(0f, 1f)
        (1f - f * 1.48f).coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (!reduceAnimation) {
                    val v = foldVelocity().coerceIn(-5.5f, 5.5f)
                    val p = foldProgress()
                    val bounce = (p - p.coerceIn(0f, 1f)).coerceIn(-0.18f, 0.18f)
                    // Elastic liquid squash-and-stretch driven by live spring velocity & rebound.
                    val stretchX = (-v * 0.011f - bounce * 0.14f).coerceIn(-0.045f, 0.045f)
                    val stretchY = (v * 0.008f + bounce * 0.10f).coerceIn(-0.035f, 0.035f)
                    scaleX = 1f + stretchX
                    scaleY = 1f + stretchY
                }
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
            .graphicsLayer {
                alpha = if (PlayerMorph.active || PlayerMorph.landingActive) 0f else 1f
            }
            .recordPlayerLayer(
                layer = { if (PlayerMorph.enabled) PlayerMorph.miniSurfaceLayer else null },
                drawInPlace = { true },
                shouldRecord = { PlayerMorph.active || PlayerMorph.landingActive || !PlayerMorph.miniFrameReady },
            )
            .then(
                if (appearance.usesBackdrop && !reduceDynamicBlur) {
                    Modifier.navigationGlassBackground(
                        backdrop = backdrop,
                        shape = { pillShape },
                        containerColor = colors.container,
                        navigationMaterial = true,
                        innerShadows = miniInnerShadows,
                        isDark = materialContext.isDark,
                        containerAlphaMultiplier = 1.05f,
                        materialContext = materialContext,
                        appearance = appearance,
                        blurRadius = miniBlurRadius,
                        highlightAlphaMultiplier = 0.85f,
                        shadowAlpha = 0.72f,
                        refractionHeight = 14.dp,
                        refractionAmount = 22.dp,
                        material = NavigationGlassMaterial.RegularMedium,
                        materialTint = miniGlassTint,
                    )
                } else {
                    Modifier
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f))
                },
            )
            .clip(pillShape)
            .miniContainerMorphSource()
            .recordPlayerLayer(
                layer = { if (PlayerMorph.enabled) PlayerMorph.miniLayer else null },
                drawInPlace = { !PlayerMorph.active && !PlayerMorph.landingActive },
                markReady = { PlayerMorph.miniFrameReady = true },
                shouldRecord = { PlayerMorph.active || PlayerMorph.landingActive || !PlayerMorph.miniFrameReady },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (PlayerMorph.miniAcceptsInput || !PlayerMorph.enabled) onExpand() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            // Avoid reading foldProgress() in composition (causes 60-120fps recomposition lag).
            // Scale smoothly in graphicsLayer instead.
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .graphicsLayer {
                        val s = lerp(1f, 34f / 38f, foldProgress().coerceIn(0f, 1f))
                        scaleX = s
                        scaleY = s
                    }
                    .playerDockArt(dock, artCorner)
                    .miniArtworkMorphSource(artCornerPx)
                    .clip(artworkShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                MiniPlayerArtwork(song, autoMixArtwork)
            }

            Spacer(Modifier.width(10.dp))

            // Title & artist with subtle right-edge fade so narrowing never hard-clips.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithCache {
                        val fadePx = 12.dp.toPx()
                        val brush = if (size.width > fadePx * 2f) {
                            Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = size.width - fadePx,
                                endX = size.width,
                            )
                        } else {
                            null
                        }
                        onDrawWithContent {
                            drawContent()
                            if (brush != null) {
                                drawRect(brush = brush, blendMode = BlendMode.DstIn)
                            }
                        }
                    },
            ) {
                Text(
                    text = song.title,
                    color = colors.content,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.then(
                        if (animationsActive && isPlaying) {
                            Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 36.dp,
                                initialDelayMillis = 2500,
                            )
                        } else {
                            Modifier
                        },
                    ),
                )
                if (song.artist.isNotBlank()) {
                    Text(
                        text = song.artist,
                        color = colors.secondaryContent,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // Play / Pause button with smooth blur-fade + scale on toggle AND subtle resize blur-fade.
            val controlSize = 36.dp
            IconButton(
                onClick = {
                    if (controlsLocked) onBlockedControl() else {
                        haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                        onPlayPause()
                    }
                },
                modifier = Modifier
                    .size(controlSize)
                    .registerMiniControlsPlayRect()
                    .graphicsLayer {
                        val f = foldProgress().coerceIn(0f, 1f)
                        val resizePulse = sin(f * PI).toFloat()
                        alpha = 1f - resizePulse * 0.14f
                    },
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.content,
                    )
                } else {
                    BlurFadePlayPauseIcon(
                        isPlaying = isPlaying,
                        tint = colors.content,
                        reduceMotion = reduceAnimation,
                        reduceBlur = reduceDynamicBlur,
                    )
                }
            }

            // Next button: Convx width-driven collapse + smooth blur-fade out as pill narrows inline.
            IconButton(
                onClick = {
                    if (extrasFraction() <= 0.25f) return@IconButton
                    if (controlsLocked) onBlockedControl() else {
                        haptics.play(Haptic.SkipNext)
                        onNext()
                    }
                },
                modifier = Modifier
                    .blurFadeScaledWidth(
                        width = controlSize,
                        reduceBlur = reduceDynamicBlur || reduceAnimation,
                        fraction = extrasFraction,
                    )
                    .height(controlSize)
                    .registerMiniControlsNextRect(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.play_next),
                    tint = colors.content,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

/**
 * Play/Pause icon with smooth scale + alpha + RenderEffect blur-fade on state swap.
 */
@Composable
private fun BlurFadePlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    reduceBlur: Boolean,
) {
    val swapAnim = remember { Animatable(1f) }
    LaunchedEffect(isPlaying) {
        if (!reduceMotion) {
            swapAnim.snapTo(0f)
            swapAnim.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        } else {
            swapAnim.snapTo(1f)
        }
    }
    AnimatedContent(
        targetState = isPlaying,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            if (reduceMotion) {
                (fadeIn(tween(1)) togetherWith fadeOut(tween(1))).using(SizeTransform(clip = false))
            } else {
                (
                    fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        scaleIn(tween(200, easing = FastOutSlowInEasing), initialScale = 0.42f)
                    ) togetherWith (
                    fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                        scaleOut(tween(150, easing = FastOutSlowInEasing), targetScale = 0.42f)
                    ) using SizeTransform(clip = false)
            }
        },
        label = "glasmioMiniPlayPause",
    ) { playing ->
        // Icons.Rounded.PlayArrow has generous internal viewport padding around its
        // triangle, so size it larger than Pause to read with equal visual weight.
        val iconSize = if (playing) 22.dp else 31.dp
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val progress = swapAnim.value.coerceIn(0f, 1f)
                    val blurFrac = (1f - progress).coerceIn(0f, 1f)
                    if (!reduceMotion && !reduceBlur && blurFrac > 0.02f) {
                        renderEffect = safeBlurRenderEffect(blurFrac * 5.dp.toPx())
                    }
                    // Optical alignment from Convx: slight right nudge on Play triangle.
                    translationX = if (!playing) 1.dp.toPx() else 0f
                },
        )
    }
}

/**
 * Convx `scaledWidth` enhanced with smooth RenderEffect blur-fade + scale as the
 * mini-player narrows from expanded full-width into the inline gap between circles.
 */
private fun Modifier.blurFadeScaledWidth(
    width: Dp,
    reduceBlur: Boolean,
    fraction: () -> Float,
): Modifier = layout { measurable, constraints ->
    val f = fraction().coerceIn(0f, 1f)
    if (f < 0.04f) {
        layout(0, constraints.maxHeight.coerceAtLeast(0)) {}
    } else {
        val w = (width.roundToPx() * f).roundToInt()
        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
        layout(w, placeable.height) {
            if (w > 0) {
                placeable.placeWithLayer(0, 0) {
                    alpha = ((f - 0.04f) / 0.96f).coerceIn(0f, 1f)
                    val s = lerp(0.68f, 1f, f)
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}
