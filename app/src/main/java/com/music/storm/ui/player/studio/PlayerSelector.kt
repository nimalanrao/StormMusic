package com.music.storm.ui.player.studio

import android.util.SparseArray
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.data.mochy.MochyStyleEntry
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.PlayerTheme
import com.music.storm.ui.components.HoldToConfirmButton
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.player.LocalPlayerElementBounds
import com.music.storm.ui.player.NormalizedElementSlot
import com.music.storm.ui.player.PlayerEditableElement
import com.music.storm.ui.player.PlayerLayoutCustomization
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetSurface
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.LocalPlayerGlasmioBackdrop
import kotlin.math.abs
import kotlin.math.roundToInt

/** Selector display name ("Flagship", "Simple", "Glassy", "Poster", "Melzo"). */
fun PlayerTheme.studioDisplayName(): String = when (this) {
    PlayerTheme.DEFAULT -> "Flagship"
    PlayerTheme.SIMPLE -> "Simple"
    PlayerTheme.LEGACY -> "Glassy"
    PlayerTheme.POSTER -> "Poster"
    PlayerTheme.MELZO -> "Melzo"
    PlayerTheme.AUREN -> "Auren"
}

/** Unified style item inside the Styles carousel: Storm built-ins + imported Mochy player themes. */
sealed interface PlayerStyleOption {
    val stableKey: String
    val displayName: String

    data class BuiltIn(val theme: PlayerTheme) : PlayerStyleOption {
        override val stableKey: String get() = "builtin:${theme.name}"
        override val displayName: String get() = theme.studioDisplayName()
    }

    data class Mochy(val entry: MochyStyleEntry) : PlayerStyleOption {
        override val stableKey: String get() = "mochy:${entry.key}"
        override val displayName: String get() = entry.displayName
    }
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
 * Smoothly shrinks the live player into its carousel card, follows horizontal selector scroll,
 * AND applies the smooth Edit-mode focus zoom & pan so edits stay locked to the live player.
 */
fun Modifier.studioSheetLayer(studio: PlayerStudioState): Modifier = graphicsLayer {
    val e = studio.selector.value
    if (e <= 0.0005f) return@graphicsLayer
    val w = size.width
    val h = size.height
    val gap = CardGap.toPx()
    val g = CardGeometry(e, w, h, gap)
    val effectiveScale = g.scale * studio.editFocusScale
    scaleX = effectiveScale
    scaleY = effectiveScale
    translationX = g.centerX(studio.livePage, studio.page.value) - w / 2f + studio.editFocusPanX * e
    translationY = g.centerY - h / 2f + studio.editFocusPanY * e
    val corner = CardCorner.toPx() * e.coerceIn(0f, 1f)
    shape = cachedCornerShape(corner / effectiveScale.coerceAtLeast(0.01f))
    clip = true
}

/** Fallback normalized slots used only before live layout bounds have reported. */
private val FallbackSlots: List<NormalizedElementSlot> = listOf(
    NormalizedElementSlot("actions", PlayerEditableElement.HEADER_ACTIONS, Rect(0.74f, 0.49f, 0.94f, 0.56f)),
    NormalizedElementSlot("text", PlayerEditableElement.SONG_TEXT, Rect(0.06f, 0.49f, 0.70f, 0.57f)),
    NormalizedElementSlot("lyrics", PlayerEditableElement.LYRICS_STRIP, Rect(0.06f, 0.58f, 0.94f, 0.625f)),
    NormalizedElementSlot("seek", PlayerEditableElement.SEEK_BAR, Rect(0.06f, 0.635f, 0.94f, 0.695f)),
    NormalizedElementSlot("play", PlayerEditableElement.PLAY_BUTTON, Rect(0.38f, 0.715f, 0.62f, 0.825f)),
    NormalizedElementSlot("skip_prev", PlayerEditableElement.SKIP_BUTTONS, Rect(0.11f, 0.73f, 0.31f, 0.81f)),
    NormalizedElementSlot("skip_next", PlayerEditableElement.SKIP_BUTTONS, Rect(0.69f, 0.73f, 0.89f, 0.81f)),
    NormalizedElementSlot("volume", PlayerEditableElement.VOLUME_BAR, Rect(0.06f, 0.84f, 0.94f, 0.885f)),
    NormalizedElementSlot("bottom", PlayerEditableElement.BOTTOM_BAR, Rect(0.08f, 0.90f, 0.92f, 0.96f)),
    NormalizedElementSlot("artwork", PlayerEditableElement.ARTWORK, Rect(0.08f, 0.10f, 0.92f, 0.46f)),
)

private val HitTestOrder = mapOf(
    PlayerEditableElement.HEADER_ACTIONS to 0,
    PlayerEditableElement.SONG_TEXT to 1,
    PlayerEditableElement.LYRICS_STRIP to 2,
    PlayerEditableElement.SEEK_BAR to 3,
    PlayerEditableElement.PLAY_BUTTON to 4,
    PlayerEditableElement.SKIP_BUTTONS to 5,
    PlayerEditableElement.VOLUME_BAR to 6,
    PlayerEditableElement.BOTTOM_BAR to 7,
    PlayerEditableElement.ARTWORK to 8,
)

private fun PlayerEditableElement.preferredFocusZoom(): Float = when (this) {
    PlayerEditableElement.ARTWORK -> 1.12f
    PlayerEditableElement.BACKDROP_BLUR -> 0.94f
    PlayerEditableElement.SONG_TEXT -> 1.32f
    PlayerEditableElement.HEADER_ACTIONS -> 1.38f
    PlayerEditableElement.LYRICS_STRIP -> 1.32f
    PlayerEditableElement.SEEK_BAR -> 1.30f
    PlayerEditableElement.PLAY_BUTTON -> 1.36f
    PlayerEditableElement.SKIP_BUTTONS -> 1.28f
    PlayerEditableElement.VOLUME_BAR -> 1.30f
    PlayerEditableElement.BOTTOM_BAR -> 1.32f
}

private data class ScreenElementBox(
    val slotKey: String,
    val element: PlayerEditableElement,
    val rect: Rect,
)

/**
 * Converts measured normalized resting slots into exact screen-space rects, applying the
 * live zoom/pan transform AND each element's custom offset & scale around its true pivot.
 */
private fun resolveScreenBoxes(
    slots: List<NormalizedElementSlot>,
    g: CardGeometry,
    cardCenterX: Float,
    cardCenterY: Float,
    w: Float,
    h: Float,
    focusScale: Float,
    focusPanX: Float,
    focusPanY: Float,
    densityScale: Float,
    custom: PlayerLayoutCustomization,
): List<ScreenElementBox> {
    val effScale = g.scale * focusScale
    val effW = w * effScale
    val effH = h * effScale
    val cardLeft = cardCenterX + focusPanX * g.e - effW / 2f
    val cardTop = cardCenterY + focusPanY * g.e - effH / 2f
    val dpToScreenPx = densityScale * effScale
    val padPx = 4f * densityScale * effScale

    return slots
        .sortedBy { HitTestOrder[it.element] ?: 99 }
        .map { slot ->
            val el = slot.element
            val tr = custom[el]
            val baseLeft = cardLeft + effW * slot.rect.left
            val baseTop = cardTop + effH * slot.rect.top
            val baseRight = cardLeft + effW * slot.rect.right
            val baseBottom = cardTop + effH * slot.rect.bottom
            val baseW = (baseRight - baseLeft).coerceAtLeast(1f)
            val baseH = (baseBottom - baseTop).coerceAtLeast(1f)

            // Match the exact transformOrigin used in NowPlayingScreen / PlayerControls
            val pivotX = if (el == PlayerEditableElement.SONG_TEXT || el == PlayerEditableElement.LYRICS_STRIP) {
                baseLeft
            } else {
                (baseLeft + baseRight) * 0.5f
            }
            val pivotY = (baseTop + baseBottom) * 0.5f
            // PLAY_BUTTON and SKIP_BUTTONS apply size directly via layout (already reflected in slot.rect),
            // whereas the other elements apply scale via graphicsLayer.
            val visualScale = when (el) {
                PlayerEditableElement.PLAY_BUTTON,
                PlayerEditableElement.SKIP_BUTTONS,
                PlayerEditableElement.BACKDROP_BLUR -> 1f
                else -> tr.scale
            }
            val scaledW = baseW * visualScale
            val scaledH = baseH * visualScale
            val dx = tr.offsetX * dpToScreenPx
            val dy = tr.offsetY * dpToScreenPx

            val left = if (el == PlayerEditableElement.SONG_TEXT || el == PlayerEditableElement.LYRICS_STRIP) {
                pivotX + dx
            } else {
                pivotX - scaledW * 0.5f + dx
            }
            val top = pivotY - scaledH * 0.5f + dy

            ScreenElementBox(
                slotKey = slot.slotKey,
                element = el,
                rect = Rect(
                    left = left - padPx,
                    top = top - padPx,
                    right = left + scaledW + padPx,
                    bottom = top + scaledH + padPx,
                ),
            )
        }
}

private data class EditorSheetKey(
    val target: PlayerEditableElement?,
    val subTab: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSelectorOverlay(
    studio: PlayerStudioState,
    styles: List<PlayerStyleOption>,
    onSet: (Int, Float) -> Unit,
    onEdit: (Int) -> Unit,
    showMochyAddButton: Boolean = false,
    onAddMochyTheme: () -> Unit = {},
    onCustomiseMochy: (MochyStyleEntry) -> Unit = {},
    previewContent: @Composable (PlayerStyleOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by remember(studio) {
        derivedStateOf { studio.selector.value > 0.0005f || studio.stage == StudioStage.SELECTOR }
    }
    if (!shown) return
    val active = studio.stage == StudioStage.SELECTOR
    val haptics = rememberHaptics()
    val boundsRegistry = LocalPlayerElementBounds.current
    var editMode by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf<PlayerEditableElement?>(null) }
    // 0 = Size / Thickness, 1 = Move (X / Y)
    var editSubTab by remember { mutableIntStateOf(0) }
    var draggingElement by remember { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (!active) {
            editMode = false
            selectedTarget = null
            draggingElement = false
        }
    }
    LaunchedEffect(selectedTarget) {
        if (selectedTarget == PlayerEditableElement.BACKDROP_BLUR) {
            editSubTab = 0
        }
    }

    val playScale by AppSettings.playerPlayButtonScale.collectAsStateWithLifecycle()
    val skipScale by AppSettings.playerSkipButtonScale.collectAsStateWithLifecycle()
    val seekThickness by AppSettings.playerSeekBarThicknessDp.collectAsStateWithLifecycle()
    val volThickness by AppSettings.playerVolumeBarThicknessDp.collectAsStateWithLifecycle()
    val layoutCustom by AppSettings.playerLayoutCustomization.collectAsStateWithLifecycle()
    val hidePlayerHandle by AppSettings.hidePlayerHandle.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()

    val interactiveReady by remember(studio) {
        derivedStateOf {
            studio.stage == StudioStage.SELECTOR &&
                studio.selector.value >= 0.985f &&
                !studio.selector.settling &&
                !studio.page.settling
        }
    }
    if (active) BackHandler {
        if (editMode) {
            if (selectedTarget != null) {
                selectedTarget = null
            } else {
                editMode = false
            }
        } else if (interactiveReady) {
            studio.back()
        }
    }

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
    val focusedOption = styles.getOrNull(focused)
    val canEditFlagship = (focusedOption as? PlayerStyleOption.BuiltIn)?.theme == PlayerTheme.DEFAULT
    val focusedMochy = (focusedOption as? PlayerStyleOption.Mochy)?.entry
    val showBottomEditButton = canEditFlagship || focusedMochy != null
    LaunchedEffect(canEditFlagship) {
        if (!canEditFlagship && editMode) {
            editMode = false
            selectedTarget = null
            draggingElement = false
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val gapPx = with(density) { CardGap.toPx() }
        fun geometry() = CardGeometry(studio.selector.value, w, h, gapPx)
        val resting = remember(w, h, gapPx) { CardGeometry(1f, w, h, gapPx) }
        val restingBottomPx = resting.centerY + resting.cardH / 2f
        val cardsTopPx = with(density) { (statusTop + 58.dp).toPx() }
        val cardsBottomPx = restingBottomPx + with(density) { 18.dp.toPx() }

        // Live measured height of the bottom Glasmio editor sheet so the preview NEVER hides behind it
        val defaultSheetReservePx = with(density) { 296.dp.toPx() }
        var measuredSheetHeightPx by remember { mutableFloatStateOf(0f) }
        val targetSheetHeightPx = if (editMode) {
            if (measuredSheetHeightPx > 1f) measuredSheetHeightPx else defaultSheetReservePx
        } else {
            0f
        }
        val animSheetHeightPx by animateFloatAsState(
            targetValue = targetSheetHeightPx,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
            label = "editSheetHeight",
        )

        val editViewportTopPx = cardsTopPx + with(density) { 18.dp.toPx() }
        val editViewportBottomPx = (h - animSheetHeightPx - with(density) { 12.dp.toPx() })
            .coerceAtLeast(editViewportTopPx + with(density) { 140.dp.toPx() })
        val editViewportHeightPx = (editViewportBottomPx - editViewportTopPx).coerceAtLeast(140f)
        val editViewportCenterY = (editViewportTopPx + editViewportBottomPx) * 0.5f

        // Real measured slots from Flagship player (fallback only until first layout frame completes)
        val liveSlots: List<NormalizedElementSlot> = remember(boundsRegistry) {
            derivedStateOf {
                boundsRegistry?.snapshot()?.takeIf { it.isNotEmpty() } ?: FallbackSlots
            }
        }.value

        // Fit the entire Flagship preview cleanly above the Glasmio sheet in Overview mode
        val overviewFitScale = remember(editViewportHeightPx, resting.cardH) {
            val fit = (editViewportHeightPx / resting.cardH.coerceAtLeast(1f)).coerceIn(0.66f, 0.96f)
            fit
        }

        // Zoom-only focus: cleanly frame the player preview above the editor sheet without
        // ever panning or chasing elements while dragging them around.
        val targetZoom = when {
            !editMode -> 1f
            selectedTarget == null || selectedTarget == PlayerEditableElement.BACKDROP_BLUR -> overviewFitScale
            else -> (overviewFitScale * 1.06f).coerceIn(0.76f, 1.04f)
        }
        val targetPanX = 0f
        val targetPanY = if (editMode) {
            (editViewportCenterY - resting.centerY).coerceIn(-h * 0.24f, h * 0.08f)
        } else 0f

        val focusSpring = remember { spring<Float>(dampingRatio = 0.86f, stiffness = 310f) }
        val animFocusScale by animateFloatAsState(targetZoom, focusSpring, label = "editZoom")
        val animFocusPanX by animateFloatAsState(targetPanX, focusSpring, label = "editPanX")
        val animFocusPanY by animateFloatAsState(targetPanY, focusSpring, label = "editPanY")
        val sideCardsAlpha by animateFloatAsState(
            targetValue = if (editMode) 0f else 1f,
            animationSpec = tween(220),
            label = "editSideCardsAlpha",
        )
        // Overview dashed outlines smoothly fade completely out when an element is selected —
        // eliminates overlapping ghost skeleton clutter completely!
        val overviewOutlinesAlpha by animateFloatAsState(
            targetValue = if (editMode && selectedTarget == null) 1f else 0f,
            animationSpec = tween(210),
            label = "overviewOutlinesAlpha",
        )
        val selectedOutlineAlpha by animateFloatAsState(
            targetValue = if (editMode && selectedTarget != null && selectedTarget != PlayerEditableElement.BACKDROP_BLUR) 1f else 0f,
            animationSpec = tween(200),
            label = "selectedOutlineAlpha",
        )

        SideEffect {
            studio.editFocusScale = animFocusScale
            studio.editFocusPanX = animFocusPanX
            studio.editFocusPanY = animFocusPanY
        }

        val currentSelected by rememberUpdatedState(selectedTarget)
        val currentCustom by rememberUpdatedState(layoutCustom)
        val currentFocusScale by rememberUpdatedState(animFocusScale)
        val currentFocusPanX by rememberUpdatedState(animFocusPanX)
        val currentFocusPanY by rememberUpdatedState(animFocusPanY)
        val currentLiveSlots by rememberUpdatedState(liveSlots)
        val currentSheetHeightPx by rememberUpdatedState(animSheetHeightPx)

        // Root container: Preview gesture surface is a SEPARATE sibling below the header & Glasmio sheet,
        // so touches on the sheet, overview pills, sliders, or Hold-to-Reset button NEVER reach the preview!
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Interactive preview & carousel gesture layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!active) Modifier else Modifier.pointerInput(columnCount, w, h, cardsTopPx, editMode) {
                            awaitEachGesture {
                                // Non-live preview cards use .inert() on Initial pass to block inner controls,
                                // so requireUnconsumed must be false here to still allow swiping/tapping them.
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (editMode) {
                                    // Double-guard: ignore any touch inside the measured Glasmio sheet or top header
                                    if (down.position.y >= h - currentSheetHeightPx || down.position.y < cardsTopPx) {
                                        return@awaitEachGesture
                                    }
                                    down.consume()
                                    val sel = currentSelected
                                    val gNow = CardGeometry(1f, w, h, gapPx)
                                    val cx = gNow.centerX(focused, studio.page.value)
                                    val effScale = gNow.scale * currentFocusScale
                                    val pxPerDp = (density.density * effScale).coerceAtLeast(0.5f)
                                    val startTransform = sel?.let { currentCustom[it] }
                                    var totalDx = 0f
                                    var totalDy = 0f
                                    var moved = false
                                    var snappedX = false
                                    var snappedY = false
                                    var released = false

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                released = true
                                                break
                                            }
                                            val delta = change.positionChangeIgnoreConsumed()
                                            totalDx += delta.x
                                            totalDy += delta.y
                                            if (!moved && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                                                if (sel != null && sel.canMove) {
                                                    moved = true
                                                    draggingElement = true
                                                    haptics.play(Haptic.Tick)
                                                }
                                            }
                                            if (moved && sel != null && sel.canMove && startTransform != null) {
                                                change.consume()
                                                var nextX = (startTransform.offsetX + totalDx / pxPerDp).coerceIn(-90f, 90f)
                                                var nextY = (startTransform.offsetY + totalDy / pxPerDp).coerceIn(-120f, 120f)
                                                if (abs(nextX) < 3f) {
                                                    nextX = 0f
                                                    if (!snappedX) {
                                                        snappedX = true
                                                        haptics.play(Haptic.Tick)
                                                    }
                                                } else snappedX = false
                                                if (abs(nextY) < 3f) {
                                                    nextY = 0f
                                                    if (!snappedY) {
                                                        snappedY = true
                                                        haptics.play(Haptic.Tick)
                                                    }
                                                } else snappedY = false
                                                AppSettings.setPlayerElementOffset(sel, nextX, nextY)
                                            }
                                        }
                                    } finally {
                                        draggingElement = false
                                    }

                                    if (!moved && released) {
                                        val boxes = resolveScreenBoxes(
                                            slots = currentLiveSlots,
                                            g = gNow,
                                            cardCenterX = cx,
                                            cardCenterY = gNow.centerY,
                                            w = w,
                                            h = h,
                                            focusScale = currentFocusScale,
                                            focusPanX = currentFocusPanX,
                                            focusPanY = currentFocusPanY,
                                            densityScale = density.density,
                                            custom = currentCustom,
                                        )
                                        val hit = boxes.firstOrNull { it.rect.contains(down.position) }?.element
                                        haptics.play(Haptic.Tap)
                                        selectedTarget = hit
                                    }
                                    return@awaitEachGesture
                                }

                                // Normal Styles carousel swipe & tap gestures
                                val tracker = VelocityTracker()
                                tracker.addPointerInputChange(down)
                                val column = focused
                                val caught = studio.page.settling
                                studio.page.stop()
                                val startPage = studio.page.value
                                var dx = 0f
                                var dy = 0f
                                var mode = 0
                                var released = false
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
                        key(style.stableKey) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val g = geometry()
                                        val position = studio.page.value
                                        val live = index == studio.livePage
                                        val isFocusedCard = index == focused
                                        val visible = g.visible(index, position) &&
                                            (!live || studio.handoff.value > 0.001f)
                                        if (!visible) {
                                            alpha = 0f
                                            return@graphicsLayer
                                        }
                                        val baseAlpha = if (live) studio.handoff.value.coerceIn(0f, 1f) else 1f
                                        alpha = if (isFocusedCard) baseAlpha else baseAlpha * sideCardsAlpha
                                        val cardFocusScale = if (isFocusedCard) animFocusScale else 1f
                                        val effScale = g.scale * cardFocusScale
                                        scaleX = effScale
                                        scaleY = effScale
                                        translationX = g.centerX(index, position) - w / 2f +
                                            if (isFocusedCard) animFocusPanX * g.e else 0f
                                        translationY = g.centerY - h / 2f +
                                            if (isFocusedCard) animFocusPanY * g.e else 0f
                                        shape = cachedCornerShape(
                                            CardCorner.toPx() * g.e.coerceIn(0f, 1f) / effScale.coerceAtLeast(0.01f),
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

                // Card borders + pixel-accurate Edit outlines locked 1:1 to real measured Flagship elements
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val g = geometry()
                    if (g.e < 0.02f) return@Canvas
                    val e = g.e.coerceIn(0f, 1f)
                    val stroke = 1.dp.toPx()
                    val radius = CardCorner.toPx() * e
                    val position = studio.page.value
                    styles.indices.forEach { index ->
                        if (!g.visible(index, position)) return@forEach
                        val isFocused = index == focused
                        if (editMode && !isFocused && sideCardsAlpha <= 0.01f) return@forEach
                        val effScale = g.scale * if (isFocused) animFocusScale else 1f
                        val effW = w * effScale
                        val effH = h * effScale
                        val cx = g.centerX(index, position) + if (isFocused) animFocusPanX * e else 0f
                        val cy = g.centerY + if (isFocused) animFocusPanY * e else 0f
                        val borderAlpha = (if (editMode && isFocused) 0.42f else 0.18f) * e *
                            if (isFocused) 1f else sideCardsAlpha
                        drawRoundRect(
                            color = Color.White.copy(alpha = borderAlpha),
                            topLeft = Offset(cx - effW / 2f + stroke / 2f, cy - effH / 2f + stroke / 2f),
                            size = Size(effW - stroke, effH - stroke),
                            cornerRadius = CornerRadius(radius),
                            style = Stroke(if (editMode && isFocused) 1.5.dp.toPx() else stroke),
                        )

                        if (editMode && isFocused && e > 0.9f) {
                            val boxes = resolveScreenBoxes(
                                slots = liveSlots,
                                g = g,
                                cardCenterX = g.centerX(index, position),
                                cardCenterY = g.centerY,
                                w = w,
                                h = h,
                                focusScale = animFocusScale,
                                focusPanX = animFocusPanX,
                                focusPanY = animFocusPanY,
                                densityScale = density.density,
                                custom = layoutCustom,
                            )
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                            val maxCorner = 14.dp.toPx()

                            // Overview dashed outlines — cleanly fade out to 0 when any element is focused
                            if (overviewOutlinesAlpha > 0.01f) {
                                boxes.forEach { box ->
                                    val r = minOf(maxCorner, box.rect.height * 0.36f, box.rect.width * 0.36f)
                                        .coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.055f * overviewOutlinesAlpha),
                                        topLeft = box.rect.topLeft,
                                        size = box.rect.size,
                                        cornerRadius = CornerRadius(r),
                                    )
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.56f * overviewOutlinesAlpha),
                                        topLeft = box.rect.topLeft,
                                        size = box.rect.size,
                                        cornerRadius = CornerRadius(r),
                                        style = Stroke(width = 1.15.dp.toPx(), pathEffect = dash),
                                    )
                                }
                            }

                            // Selected element crisp glowing outline + thin opacity alignment guide lines on the player
                            val activeSel = selectedTarget
                            if (activeSel != null && selectedOutlineAlpha > 0.01f) {
                                val cardLeft = cx - effW / 2f
                                val cardRight = cx + effW / 2f
                                val cardTop = cy - effH / 2f
                                val cardBottom = cy + effH / 2f
                                val guideStroke = 0.75.dp.toPx()
                                val snapThreshold = 3.dp.toPx()
                                val selBox = boxes.firstOrNull { it.element == activeSel }

                                // Thin player center-axis alignment guides
                                val alignedCardCenterX = selBox != null && abs(selBox.rect.center.x - cx) <= snapThreshold
                                val alignedCardCenterY = selBox != null && abs(selBox.rect.center.y - cy) <= snapThreshold
                                val baseAxisAlpha = (if (draggingElement) 0.24f else 0.14f) * selectedOutlineAlpha
                                val snapAxisAlpha = (if (draggingElement) 0.58f else 0.36f) * selectedOutlineAlpha

                                drawLine(
                                    color = Color.White.copy(alpha = if (alignedCardCenterX) snapAxisAlpha else baseAxisAlpha),
                                    start = Offset(cx, cardTop + 8.dp.toPx()),
                                    end = Offset(cx, cardBottom - 8.dp.toPx()),
                                    strokeWidth = if (alignedCardCenterX) 1.dp.toPx() else guideStroke,
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = if (alignedCardCenterY) snapAxisAlpha else baseAxisAlpha),
                                    start = Offset(cardLeft + 8.dp.toPx(), cy),
                                    end = Offset(cardRight - 8.dp.toPx(), cy),
                                    strokeWidth = if (alignedCardCenterY) 1.dp.toPx() else guideStroke,
                                )

                                if (selBox != null) {
                                    // Element's own thin cross-hair alignment lines across the player card
                                    val elemGuideAlpha = (if (draggingElement) 0.34f else 0.18f) * selectedOutlineAlpha
                                    if (!alignedCardCenterX) {
                                        drawLine(
                                            color = Color.White.copy(alpha = elemGuideAlpha),
                                            start = Offset(selBox.rect.center.x, cardTop + 8.dp.toPx()),
                                            end = Offset(selBox.rect.center.x, cardBottom - 8.dp.toPx()),
                                            strokeWidth = guideStroke,
                                        )
                                    }
                                    if (!alignedCardCenterY) {
                                        drawLine(
                                            color = Color.White.copy(alpha = elemGuideAlpha),
                                            start = Offset(cardLeft + 8.dp.toPx(), selBox.rect.center.y),
                                            end = Offset(cardRight - 8.dp.toPx(), selBox.rect.center.y),
                                            strokeWidth = guideStroke,
                                        )
                                    }
                                    // Edge alignment lines when matching another player element's left/right edge
                                    val edgeGuideAlpha = (if (draggingElement) 0.42f else 0.22f) * selectedOutlineAlpha
                                    val matchesLeft = boxes.any { it.element != activeSel && abs(it.rect.left - selBox.rect.left) <= snapThreshold }
                                    val matchesRight = boxes.any { it.element != activeSel && abs(it.rect.right - selBox.rect.right) <= snapThreshold }
                                    if (matchesLeft) {
                                        drawLine(
                                            color = Color.White.copy(alpha = edgeGuideAlpha),
                                            start = Offset(selBox.rect.left, cardTop + 8.dp.toPx()),
                                            end = Offset(selBox.rect.left, cardBottom - 8.dp.toPx()),
                                            strokeWidth = guideStroke,
                                        )
                                    }
                                    if (matchesRight) {
                                        drawLine(
                                            color = Color.White.copy(alpha = edgeGuideAlpha),
                                            start = Offset(selBox.rect.right, cardTop + 8.dp.toPx()),
                                            end = Offset(selBox.rect.right, cardBottom - 8.dp.toPx()),
                                            strokeWidth = guideStroke,
                                        )
                                    }

                                    val r = minOf(maxCorner, selBox.rect.height * 0.36f, selBox.rect.width * 0.36f)
                                        .coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.14f * selectedOutlineAlpha),
                                        topLeft = selBox.rect.topLeft,
                                        size = selBox.rect.size,
                                        cornerRadius = CornerRadius(r),
                                    )
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.96f * selectedOutlineAlpha),
                                        topLeft = selBox.rect.topLeft,
                                        size = selBox.rect.size,
                                        cornerRadius = CornerRadius(r),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle bottom scrim in carousel mode (Glasmio sheet handles edit mode!)
                if (!editMode) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val from = restingBottomPx + 2.dp.toPx()
                                val scrim = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.72f),
                                    1f to Color.Black.copy(alpha = 0.94f),
                                    startY = from,
                                    endY = h,
                                )
                                onDrawBehind {
                                    val e = studio.selector.value.coerceIn(0f, 1f)
                                    if (e > 0.01f) drawRect(scrim, topLeft = Offset(0f, from), alpha = e)
                                }
                            },
                    )
                }
            }

            // 2. Top Header: "<" blurred back button + "Styles / Edit" title
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop + 8.dp, start = 20.dp, end = 20.dp)
                    .graphicsLayer {
                        val e = studio.selector.value.coerceIn(0f, 1f)
                        translationY = -(1f - e) * (statusTop.toPx() + 70.dp.toPx())
                        alpha = e
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(enabled = interactiveReady) {
                                haptics.play(Haptic.Tap)
                                if (editMode) {
                                    if (selectedTarget != null) {
                                        selectedTarget = null
                                    } else {
                                        editMode = false
                                    }
                                } else {
                                    studio.back()
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(12.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.24f),
                                            Color.White.copy(alpha = 0.12f),
                                        ),
                                    ),
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(0.9.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (editMode) "Edit - " else "Styles - ",
                            color = Color.White,
                            fontSize = 17.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        AnimatedContent(
                            targetState = if (editMode && selectedTarget != null) {
                                selectedTarget!!.shortLabel
                            } else {
                                styles.getOrNull(focused)?.displayName.orEmpty()
                            },
                            transitionSpec = {
                                (slideInVertically(tween(240)) { it } + fadeIn(tween(200))) togetherWith
                                    (slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)))
                            },
                            label = "selectorStyleName",
                        ) { name ->
                            Text(
                                text = name,
                                color = Color.White.copy(alpha = 0.84f),
                                fontSize = 17.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Top-right "+" button to import a Mochy player theme style
                    if (!editMode && showMochyAddButton) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(enabled = interactiveReady) {
                                    haptics.play(Haptic.Tap)
                                    onAddMochyTheme()
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(12.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.24f),
                                                Color.White.copy(alpha = 0.12f),
                                            ),
                                        ),
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(0.9.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add Theme",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            // 3. Styles carousel bottom dock: pagination dots + Flagship-only "Edit" button
            if (!editMode) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val p = measurable.measure(constraints.copy(minHeight = 0))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                p.placeWithLayer(0, (restingBottomPx + 14.dp.toPx()).roundToInt()) {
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
                    Spacer(Modifier.height(14.dp))
                    // Show Edit Style for Flagship (inline layout editor) and Mochy themes (customise/remove).
                    AnimatedVisibility(
                        visible = showBottomEditButton,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)),
                    ) {
                        Row(
                            modifier = Modifier
                                .then(if (w > h) Modifier.widthIn(max = 360.dp) else Modifier)
                                .fillMaxWidth()
                                .padding(horizontal = 44.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StudioPillButton(
                                label = "Edit",
                                enabled = interactiveReady && showBottomEditButton,
                                onClick = {
                                    haptics.play(Haptic.Tap)
                                    val mochyEntry = focusedMochy
                                    if (mochyEntry != null) {
                                        onCustomiseMochy(mochyEntry)
                                    } else {
                                        com.music.storm.data.mochy.MochyThemeRegistry.select(null)
                                        if (AppSettings.playerTheme.value != PlayerTheme.DEFAULT) {
                                            AppSettings.setPlayerTheme(PlayerTheme.DEFAULT)
                                        }
                                        editMode = true
                                        selectedTarget = null
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // 4. Genuine Glasmio Liquid Glass Bottom Sheet with smooth height & content morph animation
            AnimatedVisibility(
                visible = editMode,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.86f, stiffness = 360f)) { it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
            ) {
                val darkEditorColors = remember {
                    defaultGlassColors(isDark = true, accent = Color.White)
                }
                val sheetShape = remember {
                    ContinuousRoundedRectangle(
                        topStart = 34.dp,
                        topEnd = 34.dp,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp,
                    )
                }
                val playerBackdrop = LocalPlayerGlasmioBackdrop.current ?: LocalBlurBackdrop.current
                // Non-recursive backdrop for child Glasmio controls inside the sheet
                val controlBackdrop = rememberCanvasBackdrop { drawRect(Color(0xFF1F1F24)) }
                val morphSpring = remember { spring<androidx.compose.ui.unit.IntSize>(dampingRatio = 0.84f, stiffness = 380f) }

                CompositionLocalProvider(
                    LocalGlassColors provides darkEditorColors,
                    LocalGlassBackdrop provides controlBackdrop,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (w > h) Modifier.widthIn(max = 520.dp) else Modifier)
                            .onSizeChanged { measuredSheetHeightPx = it.height.toFloat() }
                            // Solid touch barrier: stops every tap/drag inside the sheet from reaching preview elements behind it
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        GlasmioSheetSurface(
                            backdrop = playerBackdrop,
                            shape = sheetShape,
                            applyDragScale = false,
                            interactive = false,
                            glassFraction = 1f,
                            crossWindow = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .animateContentSize(animationSpec = morphSpring)
                                    .padding(top = 10.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Native iOS / Glasmio top sheet grabber handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .size(width = 42.dp, height = 4.dp)
                                        .clip(Capsule())
                                        .background(Color.White.copy(alpha = 0.34f)),
                                )

                                // Row 1: Scrollable Element Selector Pills inside the Glasmio sheet (never collides with preview!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ElementSelectorPill(
                                        label = "Overview",
                                        selected = selectedTarget == null,
                                        modified = hidePlayerHandle,
                                        onClick = {
                                            haptics.play(Haptic.Tap)
                                            selectedTarget = null
                                        },
                                    )
                                    PlayerEditableElement.entries.forEach { el ->
                                        val isModified = when (el) {
                                            PlayerEditableElement.BACKDROP_BLUR ->
                                                abs(layoutCustom.backdropBlurDp - PlayerLayoutCustomization.DEFAULT_BACKDROP_BLUR) > 0.5f
                                            PlayerEditableElement.PLAY_BUTTON ->
                                                !layoutCustom[el].isDefault || abs(playScale - 1f) > 0.01f
                                            PlayerEditableElement.SKIP_BUTTONS ->
                                                !layoutCustom[el].isDefault || abs(skipScale - 1f) > 0.01f
                                            PlayerEditableElement.SEEK_BAR ->
                                                !layoutCustom[el].isDefault || abs(seekThickness - 7f) > 0.1f
                                            PlayerEditableElement.VOLUME_BAR ->
                                                !layoutCustom[el].isDefault || abs(volThickness - 6f) > 0.1f
                                            else -> !layoutCustom[el].isDefault
                                        }
                                        ElementSelectorPill(
                                            label = el.shortLabel,
                                            selected = selectedTarget == el,
                                            modified = isModified,
                                            onClick = {
                                                haptics.play(Haptic.Tap)
                                                selectedTarget = el
                                            },
                                        )
                                    }
                                }

                                // Row 2: Morphing control body (smoothly transitions height, scale, and fade between tabs)
                                val cellShape = remember { ContinuousRoundedRectangle(22.dp) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .clip(cellShape)
                                        .background(Color.White.copy(alpha = 0.07f))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), cellShape)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    AnimatedContent(
                                        targetState = EditorSheetKey(selectedTarget, editSubTab),
                                        transitionSpec = {
                                            (fadeIn(tween(210)) + scaleIn(
                                                initialScale = 0.97f,
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                            )) togetherWith (fadeOut(tween(130)) + scaleOut(
                                                targetScale = 0.98f,
                                                animationSpec = tween(130),
                                            ))
                                        },
                                        label = "editorSheetBodyMorph",
                                    ) { keyState ->
                                        val target = keyState.target
                                        val tab = keyState.subTab
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            if (target == null) {
                                                // Overview: Background Blur + Hide Player Handle toggle
                                                val blurPct = layoutCustom.backdropBlurDp.roundToInt()
                                                val blurLabel = when {
                                                    blurPct <= 0 -> "Off"
                                                    abs(layoutCustom.backdropBlurDp - PlayerLayoutCustomization.DEFAULT_BACKDROP_BLUR) < 1f -> "Default"
                                                    else -> "$blurPct%"
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Background Blur",
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = blurLabel,
                                                        color = Color.White.copy(alpha = 0.72f),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                }
                                                GlasmioSlider(
                                                    value = layoutCustom.backdropBlurDp,
                                                    onValueChange = { AppSettings.setPlayerBackdropBlurDp(it) },
                                                    valueRange = 0f..100f,
                                                    backdrop = controlBackdrop,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.75.dp)
                                                        .background(Color.White.copy(alpha = 0.10f)),
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                        ) {
                                                            val next = !hidePlayerHandle
                                                            haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                            AppSettings.setHidePlayerHandle(next)
                                                        }
                                                        .padding(vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Hide Player Handle",
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    GlasmioSwitch(
                                                        checked = hidePlayerHandle,
                                                        onCheckedChange = { next ->
                                                            haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                            AppSettings.setHidePlayerHandle(next)
                                                        },
                                                        backdrop = controlBackdrop,
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.75.dp)
                                                        .background(Color.White.copy(alpha = 0.10f)),
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                        ) {
                                                            val next = !hideVolumeBar
                                                            haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                            AppSettings.setHideVolumeBar(next)
                                                        }
                                                        .padding(vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Hide Volume Slider",
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    GlasmioSwitch(
                                                        checked = hideVolumeBar,
                                                        onCheckedChange = { next ->
                                                            haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                            AppSettings.setHideVolumeBar(next)
                                                        },
                                                        backdrop = controlBackdrop,
                                                    )
                                                }
                                            } else if (target == PlayerEditableElement.BACKDROP_BLUR) {
                                                val blurPct = layoutCustom.backdropBlurDp.roundToInt()
                                                val blurLabel = when {
                                                    blurPct <= 0 -> "Off (Removed)"
                                                    abs(layoutCustom.backdropBlurDp - PlayerLayoutCustomization.DEFAULT_BACKDROP_BLUR) < 1f -> "Default (60%)"
                                                    else -> "$blurPct%"
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Background Blur",
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = blurLabel,
                                                        color = Color.White.copy(alpha = 0.75f),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                }
                                                GlasmioSlider(
                                                    value = layoutCustom.backdropBlurDp,
                                                    onValueChange = { AppSettings.setPlayerBackdropBlurDp(it) },
                                                    valueRange = 0f..100f,
                                                    backdrop = controlBackdrop,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            } else {
                                                val transform = layoutCustom[target]
                                                val primaryTitle = when (target) {
                                                    PlayerEditableElement.SEEK_BAR,
                                                    PlayerEditableElement.VOLUME_BAR -> "Thickness"
                                                    else -> "Size"
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = target.label,
                                                        color = Color.White,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(10.dp))
                                                    GlasmioSegmentedControl(
                                                        items = remember(primaryTitle) { listOf(0 to primaryTitle, 1 to "Move") },
                                                        selected = tab,
                                                        onSelected = {
                                                            haptics.play(Haptic.Tap)
                                                            editSubTab = it
                                                        },
                                                        backdrop = controlBackdrop,
                                                        height = 32.dp,
                                                        modifier = Modifier.width(152.dp),
                                                    )
                                                }

                                                if (tab == 0) {
                                                    val (sliderValue, valueRange, valueLabel) = when (target) {
                                                        PlayerEditableElement.PLAY_BUTTON ->
                                                            Triple(playScale, 0.70f..1.40f, "${(playScale * 100f).roundToInt()}%")
                                                        PlayerEditableElement.SKIP_BUTTONS ->
                                                            Triple(skipScale, 0.70f..1.40f, "${(skipScale * 100f).roundToInt()}%")
                                                        PlayerEditableElement.SEEK_BAR ->
                                                            Triple(seekThickness, 3.5f..14.0f, "${"%.1f".format(seekThickness)} dp")
                                                        PlayerEditableElement.VOLUME_BAR ->
                                                            Triple(volThickness, 3.5f..14.0f, "${"%.1f".format(volThickness)} dp")
                                                        else ->
                                                            Triple(transform.scale, 0.70f..1.40f, "${(transform.scale * 100f).roundToInt()}%")
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text(
                                                            text = primaryTitle,
                                                            color = Color.White.copy(alpha = 0.78f),
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                        Text(
                                                            text = valueLabel,
                                                            color = Color.White,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                    }
                                                    GlasmioSlider(
                                                        value = sliderValue,
                                                        onValueChange = { v ->
                                                            when (target) {
                                                                PlayerEditableElement.PLAY_BUTTON -> AppSettings.setPlayerPlayButtonScale(v)
                                                                PlayerEditableElement.SKIP_BUTTONS -> AppSettings.setPlayerSkipButtonScale(v)
                                                                PlayerEditableElement.SEEK_BAR -> AppSettings.setPlayerSeekBarThicknessDp(v)
                                                                PlayerEditableElement.VOLUME_BAR -> AppSettings.setPlayerVolumeBarThicknessDp(v)
                                                                else -> AppSettings.setPlayerElementScale(target, v)
                                                            }
                                                        },
                                                        valueRange = valueRange,
                                                        backdrop = controlBackdrop,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    if (target == PlayerEditableElement.VOLUME_BAR) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(0.75.dp)
                                                                .background(Color.White.copy(alpha = 0.10f)),
                                                        )
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                ) {
                                                                    val next = !hideVolumeBar
                                                                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                                    AppSettings.setHideVolumeBar(next)
                                                                }
                                                                .padding(vertical = 2.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = "Hide Volume Slider",
                                                                color = Color.White,
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            Spacer(Modifier.width(12.dp))
                                                            GlasmioSwitch(
                                                                checked = hideVolumeBar,
                                                                onCheckedChange = { next ->
                                                                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                                                    AppSettings.setHideVolumeBar(next)
                                                                },
                                                                backdrop = controlBackdrop,
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text("Horizontal (X)", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp)
                                                        Text(formatSignedDp(transform.offsetX), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    GlasmioSlider(
                                                        value = transform.offsetX,
                                                        onValueChange = { x ->
                                                            val snapped = if (abs(x) < 2.5f) 0f else x
                                                            AppSettings.setPlayerElementOffset(target, snapped, transform.offsetY)
                                                        },
                                                        valueRange = -90f..90f,
                                                        backdrop = controlBackdrop,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text("Vertical (Y)", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp)
                                                        Text(formatSignedDp(transform.offsetY), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    GlasmioSlider(
                                                        value = transform.offsetY,
                                                        onValueChange = { y ->
                                                            val snapped = if (abs(y) < 2.5f) 0f else y
                                                            AppSettings.setPlayerElementOffset(target, transform.offsetX, snapped)
                                                        },
                                                        valueRange = -120f..120f,
                                                        backdrop = controlBackdrop,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Row 3: Hold-to-Reset + Done
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val activeTarget = selectedTarget
                                    HoldToConfirmButton(
                                        label = if (activeTarget != null) "Reset ${activeTarget.shortLabel}" else "Hold to Reset All",
                                        holdLabel = "Resetting…",
                                        tapHintLabel = "Press & hold",
                                        icon = Icons.Rounded.RestartAlt,
                                        fillColor = Color(0xFFFF453A),
                                        contentColor = Color(0xFFFF6961),
                                        height = 46.dp,
                                        onConfirmed = {
                                            if (activeTarget != null) {
                                                AppSettings.resetPlayerElement(activeTarget)
                                            } else {
                                                AppSettings.resetPlayerControlCustomization()
                                            }
                                        },
                                        modifier = Modifier.weight(1.32f),
                                    )
                                    StudioPillButton(
                                        label = "Done",
                                        enabled = interactiveReady,
                                        primary = true,
                                        onClick = {
                                            haptics.play(Haptic.Tap)
                                            editMode = false
                                            selectedTarget = null
                                        },
                                        modifier = Modifier.weight(0.68f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSignedDp(dp: Float): String {
    val v = dp.roundToInt()
    return when {
        v > 0 -> "+${v}dp"
        v < 0 -> "${v}dp"
        else -> "0dp"
    }
}

@Composable
private fun ElementSelectorPill(
    label: String,
    selected: Boolean,
    modified: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(Capsule())
            .background(
                if (selected) Color.White else Color.White.copy(alpha = 0.12f),
            )
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = if (selected) 0.90f else 0.22f),
                shape = Capsule(),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF141416) else Color.White.copy(alpha = 0.92f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun StudioPillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(Capsule())
            .background(if (primary) Color.White else Color.White.copy(alpha = 0.16f))
            .border(0.8.dp, Color.White.copy(alpha = if (primary) 0.72f else 0.24f), Capsule())
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) Color(0xFF141416) else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
