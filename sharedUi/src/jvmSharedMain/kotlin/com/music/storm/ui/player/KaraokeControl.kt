package com.music.storm.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.lyrics.LyricsSource
import com.music.storm.ui.components.optimizedHazeEffect
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import com.music.storm.sharedui.resources.Res
import com.music.storm.sharedui.resources.karaoke_device_too_slow
import com.music.storm.sharedui.resources.karaoke_failed
import com.music.storm.sharedui.resources.karaoke_not_on_output
import com.music.storm.sharedui.resources.karaoke_preparing
import com.music.storm.sharedui.resources.karaoke_start
import com.music.storm.sharedui.resources.karaoke_stem_bass
import com.music.storm.sharedui.resources.karaoke_stem_drums
import com.music.storm.sharedui.resources.karaoke_stem_other
import com.music.storm.sharedui.resources.karaoke_stem_vocals
import com.music.storm.sharedui.resources.karaoke_stop
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * All lyrics controls — Lyrics (provider & timing), Karaoke, Translation, and
 * Romanization — consolidated under one blurred circular glass button on the right.
 */
@Composable
internal fun LyricsToggles(
    translation: LyricsTranslationUi,
    lyrics: List<LyricLine>?,
    karaoke: Boolean,
    left: Boolean,
    enabled: Boolean = true,
    onKaraokeTouch: () -> Unit = {},
    karaokeSheetOpen: Boolean = false,
    onOpenKaraokeSheet: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    lyricsSource: LyricsSource? = null,
    onOpenLyricsProviders: (() -> Unit)? = null,
    onOpenLyricsOffset: (() -> Unit)? = null,
) {
    // Everything lives under the single right-side blurred circle button now.
    if (left) return
    LyricsToolsButton(
        translation = translation,
        lyrics = lyrics,
        karaoke = karaoke,
        enabled = enabled,
        hazeState = hazeState,
        lyricsSource = lyricsSource,
        menuOpen = karaokeSheetOpen,
        onToggleMenu = onOpenKaraokeSheet,
        onOpenLyricsProviders = onOpenLyricsProviders,
        onOpenLyricsOffset = onOpenLyricsOffset,
        onTouch = onKaraokeTouch,
    )
}

/**
 * Single larger blurred circular glass button on the right side of the lyrics panel
 * that houses Lyrics (provider & sync offset), Translation, Romanization, and Karaoke
 * inside a 1:1 Glasmio Liquid Glass menu with switches.
 *
 * The icon stays fixed as the Lyrics glyph and does not bounce or swap when toggled.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun LyricsToolsButton(
    translation: LyricsTranslationUi,
    lyrics: List<LyricLine>?,
    karaoke: Boolean,
    enabled: Boolean = true,
    hazeState: HazeState? = null,
    lyricsSource: LyricsSource? = null,
    menuOpen: Boolean = false,
    onToggleMenu: (() -> Unit)? = null,
    onOpenLyricsProviders: (() -> Unit)? = null,
    onOpenLyricsOffset: (() -> Unit)? = null,
    onTouch: () -> Unit = {},
) {
    val settings = PlayerSettings
    val karaokeOn by settings.karaokeEnabled.collectAsStateWithLifecycle()
    val karaokeStatus by settings.karaokeStatus.collectAsStateWithLifecycle()
    val karaokeProgress by settings.karaokeProgress.collectAsStateWithLifecycle()
    val karaokeEngineMode by settings.karaokeEngineMode.collectAsStateWithLifecycle()
    val karaokeMix by settings.karaokeMix.collectAsStateWithLifecycle()
    val karaokeUnsupported by settings.karaokeUnsupported.collectAsStateWithLifecycle()
    val lyricsOffsetMs by settings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val reduceDynamicBlur by settings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()

    var localOpen by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    val isOpen = if (onToggleMenu != null) menuOpen else localOpen
    val closeMenu: () -> Unit = {
        onTouch()
        if (onToggleMenu != null) {
            if (menuOpen) onToggleMenu()
        } else {
            localOpen = false
        }
    }

    LaunchedEffect(isOpen) {
        if (isOpen) onTouch()
    }

    val interactionSource = remember { MutableInteractionSource() }
    val glassRim = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.44f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.28f),
            ),
        )
    }
    val blurModifier = if (hazeState != null && !reduceDynamicBlur) {
        Modifier.optimizedHazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color.Transparent,
                tints = listOf(HazeTint(Color(0xFF1A1A20).copy(alpha = 0.36f))),
                blurRadius = 22.dp,
                noiseFactor = 0f,
                fallbackTint = HazeTint(Color(0xFF1E1E24).copy(alpha = 0.62f)),
            ),
        ) {
            canDrawArea = { true }
        }
    } else {
        Modifier.background(Color(0xFF1E1E24).copy(alpha = 0.62f))
    }

    val hasLyrics = !lyrics.isNullOrEmpty()
    val transLoading = translation.translationState is LyricsTranslationUiState.Loading
    val transSame = translation.translationState is LyricsTranslationUiState.SameLanguage
    val romLoading = translation.romanizationState is LyricsTranslationUiState.Loading
    val romSame = translation.romanizationState is LyricsTranslationUiState.SameLanguage

    val frost = LocalPlayerFrost.current
    Box(contentAlignment = Alignment.Center) {
        // Static blurred / Auren Liquid Glass circle button (no bounce, fixed Lyrics icon)
        val circleModifier = if (frost != null) {
            with(frost) {
                Modifier.playerGlassCircle(CircleShape) {
                    clip(CircleShape)
                        .then(blurModifier)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.05f),
                                ),
                            ),
                        )
                        .border(width = 1.dp, brush = glassRim, shape = CircleShape)
                }
            }
        } else {
            Modifier
                .clip(CircleShape)
                .then(blurModifier)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.05f),
                        ),
                    ),
                )
                .border(width = 1.dp, brush = glassRim, shape = CircleShape)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) anchorBounds = coords.boundsInWindow()
                }
                .then(circleModifier)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                ) {
                    onTouch()
                    haptics.play(Haptic.Tap)
                    if (onToggleMenu != null) {
                        onToggleMenu()
                    } else {
                        localOpen = !localOpen
                    }
                }
                .semantics { contentDescription = "Lyrics, Karaoke, Translation and Romanization" },
        ) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(22.dp),
            )
        }

        // On Android, delegate 1:1 to Glasmio's Liquid Menu popover (`IosMenuPopover` + `GlasmioSwitch`).
        val hostHandled = PlayerPlatform.host.LyricsToolsMenu(
            open = isOpen,
            anchor = anchorBounds,
            hazeState = hazeState,
            lyricsSource = lyricsSource,
            hasLyrics = hasLyrics,
            karaokeFeature = karaoke,
            showingTranslation = translation.showingTranslation,
            translationLoading = transLoading,
            translationSameLanguage = transSame,
            onToggleTranslation = {
                onTouch()
                translation.toggleTranslation()
            },
            showingRomanization = translation.showingRomanization,
            romanizationLoading = romLoading,
            romanizationSameLanguage = romSame,
            onToggleRomanization = {
                onTouch()
                translation.toggleRomanization()
            },
            onOpenLyricsProviders = onOpenLyricsProviders?.let { open ->
                {
                    haptics.play(Haptic.Tap)
                    closeMenu()
                    open()
                }
            },
            onOpenLyricsOffset = onOpenLyricsOffset?.let { open ->
                {
                    haptics.play(Haptic.Tap)
                    closeMenu()
                    open()
                }
            },
            onDismiss = closeMenu,
            onTouch = onTouch,
        )

        if (!hostHandled && isOpen) {
            val density = LocalDensity.current
            val gapPx = with(density) { 12.dp.roundToPx() }
            val marginPx = with(density) { 14.dp.roundToPx() }
            val positionProvider = remember(gapPx, marginPx) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset {
                        val x = (anchorBounds.right - popupContentSize.width)
                            .coerceIn(
                                marginPx,
                                (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx),
                            )
                        val y = (anchorBounds.top - popupContentSize.height - gapPx)
                            .coerceAtLeast(marginPx)
                        return IntOffset(x, y)
                    }
                }
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = closeMenu,
                properties = PopupProperties(focusable = true),
            ) {
                var shown by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { shown = true }
                // Critically-damped Glasmio Liquid Menu open/close (no bounce).
                AnimatedVisibility(
                    visible = shown,
                    enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 360f,
                            ),
                            initialScale = 0.86f,
                            transformOrigin = TransformOrigin(0.92f, 1f),
                        ),
                    exit = fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                            targetScale = 0.88f,
                            transformOrigin = TransformOrigin(0.92f, 1f),
                        ),
                ) {
                    LyricsToolsUnifiedCard(
                        hazeState = hazeState,
                        reduceDynamicBlur = reduceDynamicBlur,
                        lyricsSource = lyricsSource,
                        lyricsOffsetMs = lyricsOffsetMs,
                        hasLyrics = hasLyrics,
                        translation = translation,
                        karaokeEnabledFeature = karaoke,
                        karaokeOn = karaokeOn,
                        karaokeStatus = karaokeStatus,
                        karaokeProgress = karaokeProgress,
                        karaokeEngineMode = karaokeEngineMode,
                        karaokeMix = karaokeMix,
                        karaokeUnsupported = karaokeUnsupported,
                        onOpenLyricsProviders = onOpenLyricsProviders?.let { open ->
                            {
                                haptics.play(Haptic.Tap)
                                closeMenu()
                                open()
                            }
                        },
                        onOpenLyricsOffset = onOpenLyricsOffset?.let { open ->
                            {
                                haptics.play(Haptic.Tap)
                                closeMenu()
                                open()
                            }
                        },
                        onToggleTranslation = {
                            onTouch()
                            translation.toggleTranslation()
                        },
                        onToggleRomanization = {
                            onTouch()
                            translation.toggleRomanization()
                        },
                        onToggleKaraoke = {
                            onTouch()
                            val next = !karaokeOn
                            haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                            settings.setKaraokeEnabled(next)
                        },
                        onKaraokeEngineModeChange = { mode ->
                            onTouch()
                            haptics.play(Haptic.Tap)
                            settings.setKaraokeEngineMode(mode)
                        },
                        onKaraokeLevelChange = { stem, value ->
                            onTouch()
                            if (!karaokeOn && !karaokeUnsupported) settings.setKaraokeEnabled(true)
                            settings.setKaraokeLevel(stem, value)
                        },
                        onKaraokeInstrumentalChange = { value ->
                            onTouch()
                            if (!karaokeOn && !karaokeUnsupported) settings.setKaraokeEnabled(true)
                            settings.setKaraokeLevel(KaraokeStem.Drums, value)
                            settings.setKaraokeLevel(KaraokeStem.Bass, value)
                            settings.setKaraokeLevel(KaraokeStem.Other, value)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalHazeApi::class)
@Composable
private fun LyricsToolsUnifiedCard(
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    lyricsSource: LyricsSource?,
    lyricsOffsetMs: Int,
    hasLyrics: Boolean,
    translation: LyricsTranslationUi,
    karaokeEnabledFeature: Boolean,
    karaokeOn: Boolean,
    karaokeStatus: KaraokeStatus,
    karaokeProgress: Float,
    karaokeEngineMode: Int,
    karaokeMix: KaraokeMix,
    karaokeUnsupported: Boolean,
    onOpenLyricsProviders: (() -> Unit)?,
    onOpenLyricsOffset: (() -> Unit)?,
    onToggleTranslation: () -> Unit,
    onToggleRomanization: () -> Unit,
    onToggleKaraoke: () -> Unit,
    onKaraokeEngineModeChange: (Int) -> Unit,
    onKaraokeLevelChange: (KaraokeStem, Float) -> Unit,
    onKaraokeInstrumentalChange: (Float) -> Unit,
) {
    val cardShape = remember { RoundedCornerShape(34.dp) }
    val glassBg = remember {
        Brush.verticalGradient(
            listOf(
                Color(0xFF2C2C34).copy(alpha = 0.80f),
                Color(0xFF18181E).copy(alpha = 0.88f),
            ),
        )
    }
    val glassRim = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.44f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.28f),
            ),
        )
    }
    val surfaceBlur = if (hazeState != null && !reduceDynamicBlur) {
        Modifier.optimizedHazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color.Transparent,
                tints = listOf(HazeTint(Color(0xFF18181E).copy(alpha = 0.56f))),
                blurRadius = 28.dp,
                noiseFactor = 0f,
                fallbackTint = HazeTint(Color(0xFF18181E).copy(alpha = 0.84f)),
            ),
        ) {
            canDrawArea = { true }
        }
    } else {
        Modifier
    }

    val pct = (karaokeProgress * 100f).roundToInt().coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = if (karaokeOn) karaokeProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 260f),
        label = "unifiedKaraokeProgress",
    )

    Column(
        modifier = Modifier
            .width(300.dp)
            .clip(cardShape)
            .then(surfaceBlur)
            .background(glassBg)
            .border(width = 1.dp, brush = glassRim, shape = cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // ---- Lyrics section: Provider & Timing ----
        if (onOpenLyricsProviders != null || onOpenLyricsOffset != null) {
            if (onOpenLyricsProviders != null) {
                UnifiedActionRow(
                    icon = Icons.Rounded.Lyrics,
                    title = "Lyrics Source",
                    subtitle = lyricsSource?.label ?: "Select provider",
                    onClick = onOpenLyricsProviders,
                )
            }
            if (onOpenLyricsOffset != null) {
                val offsetLabel = when {
                    lyricsOffsetMs > 0 -> "+${lyricsOffsetMs} ms"
                    lyricsOffsetMs < 0 -> "${lyricsOffsetMs} ms"
                    else -> "0 ms"
                }
                UnifiedActionRow(
                    icon = Icons.Rounded.Tune,
                    title = "Lyrics Timing",
                    subtitle = offsetLabel,
                    onClick = onOpenLyricsOffset,
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.5.dp)
        }

        // ---- Translation ----
        val transLoading = translation.translationState is LyricsTranslationUiState.Loading
        val transSame = translation.translationState is LyricsTranslationUiState.SameLanguage
        UnifiedToggleRow(
            icon = Icons.Rounded.Translate,
            title = "Translation",
            subtitle = when {
                transLoading -> "Translating…"
                translation.showingTranslation -> "Showing below lyrics"
                transSame -> "Already in your language"
                else -> "Translate lyrics"
            },
            active = translation.showingTranslation,
            loading = transLoading,
            enabled = hasLyrics && !transSame,
            onClick = onToggleTranslation,
        )

        // ---- Romanization ----
        val romLoading = translation.romanizationState is LyricsTranslationUiState.Loading
        val romSame = translation.romanizationState is LyricsTranslationUiState.SameLanguage
        UnifiedToggleRow(
            icon = Icons.Rounded.Language,
            title = "Romanization",
            subtitle = when {
                romLoading -> "Romanizing…"
                translation.showingRomanization -> "Showing pronunciation"
                romSame -> "Already romanized"
                else -> "Pronunciation guide"
            },
            active = translation.showingRomanization,
            loading = romLoading,
            enabled = hasLyrics && !romSame,
            onClick = onToggleRomanization,
        )

        // ---- Karaoke (with inline collapsible stem mixer) ----
        if (karaokeEnabledFeature) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.5.dp)
            val karaokeStatusText = when {
                karaokeUnsupported -> stringResource(Res.string.karaoke_device_too_slow)
                !karaokeOn -> "Vocal & stem mixer"
                karaokeStatus == KaraokeStatus.NotOnThisOutput -> stringResource(Res.string.karaoke_not_on_output)
                karaokeStatus == KaraokeStatus.Failed -> stringResource(Res.string.karaoke_failed)
                karaokeStatus == KaraokeStatus.Preparing -> if (pct > 0) "Preparing · $pct%" else stringResource(Res.string.karaoke_preparing)
                pct >= 100 -> "Separated · 100%"
                else -> "Separating · $pct%"
            }
            UnifiedToggleRow(
                icon = Icons.Rounded.MicExternalOn,
                title = "Karaoke",
                subtitle = karaokeStatusText,
                active = karaokeOn,
                loading = karaokeOn && karaokeStatus == KaraokeStatus.Preparing,
                enabled = !karaokeUnsupported,
                onClick = onToggleKaraoke,
            )

            AnimatedVisibility(
                visible = karaokeOn && !karaokeUnsupported,
                enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = 420f)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (karaokeStatus != KaraokeStatus.Failed && karaokeStatus != KaraokeStatus.NotOnThisOutput) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.70f),
                                                Color.White.copy(alpha = 0.96f),
                                            ),
                                        ),
                                    ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0 to "Storm", 1 to "ONNX").forEach { (mode, label) ->
                            val selected = karaokeEngineMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else Color.Transparent)
                                    .clickable { onKaraokeEngineModeChange(mode) }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color(0xFF141416) else Color.White.copy(alpha = 0.78f),
                                )
                            }
                        }
                    }

                    if (karaokeEngineMode == 1) {
                        AppleMusicGlasmioStemSlider(
                            stem = KaraokeStem.Vocals,
                            value = karaokeMix[KaraokeStem.Vocals],
                            active = karaokeOn,
                            onValueChange = { onKaraokeLevelChange(KaraokeStem.Vocals, it) },
                        )
                        val instLevel = ((karaokeMix.drums + karaokeMix.bass + karaokeMix.other) / 3f).coerceIn(0f, 1f)
                        AppleMusicGlasmioStemSlider(
                            stem = KaraokeStem.Other,
                            value = instLevel,
                            active = karaokeOn,
                            labelOverride = "Instrumental",
                            onValueChange = onKaraokeInstrumentalChange,
                        )
                    } else {
                        val stems = remember {
                            listOf(
                                KaraokeStem.Vocals,
                                KaraokeStem.Drums,
                                KaraokeStem.Bass,
                                KaraokeStem.Other,
                            )
                        }
                        stems.forEach { stem ->
                            AppleMusicGlasmioStemSlider(
                                stem = stem,
                                value = karaokeMix[stem],
                                active = karaokeOn,
                                onValueChange = { onKaraokeLevelChange(stem, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(17.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun UnifiedToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) Color.White else Color.White.copy(alpha = 0.12f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 1.8.dp,
                        color = if (active) Color(0xFF141416) else Color.White,
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) Color(0xFF141416) else Color.White.copy(alpha = if (enabled) 0.92f else 0.42f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = if (enabled) 1f else 0.48f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = if (enabled) 0.68f else 0.38f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        GlasmioCompactSwitch(
            checked = active,
            enabled = enabled,
            onCheckedChange = { onClick() },
        )
    }
}

/** Smooth critically-damped Glasmio-style capsule switch for the shared/desktop menu. */
@Composable
private fun GlasmioCompactSwitch(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        label = "glasmioCompactSwitchThumb",
    )
    val trackColor = when {
        !enabled -> Color.White.copy(alpha = 0.10f)
        checked -> Color(0xFF34C759)
        else -> Color.White.copy(alpha = 0.22f)
    }
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.75.dp, Color.White.copy(alpha = if (checked) 0.35f else 0.18f), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (enabled) 0.96f else 0.45f)),
        )
    }
}

/**
 * Karaoke mic button opening the hoisted Karaoke sheet (or local sheet fallback in side panels).
 */
@Composable
internal fun KaraokeControl(
    enabled: Boolean = true,
    onTouch: () -> Unit = {},
    sheetOpen: Boolean = false,
    onOpenSheet: (() -> Unit)? = null,
) {
    val settings = PlayerSettings
    val on by settings.karaokeEnabled.collectAsStateWithLifecycle()
    val status by settings.karaokeStatus.collectAsStateWithLifecycle()
    val progress by settings.karaokeProgress.collectAsStateWithLifecycle()
    val unsupported by settings.karaokeUnsupported.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()

    var localMenuOpen by remember { mutableStateOf(false) }
    val menuOpen = if (onOpenSheet != null) sheetOpen else localMenuOpen

    // Keep controls awake while popup is open
    LaunchedEffect(menuOpen) {
        if (menuOpen) onTouch()
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (menuOpen) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "karaokeBtnScale",
    )

    Box(contentAlignment = Alignment.Center) {
        // Circular mic trigger button
        val activeHighlight = on || menuOpen
        val bgColor = if (activeHighlight) Color.White else Color.White.copy(alpha = 0.16f)
        val iconTint = if (activeHighlight) Color(0xFF141416) else Color.White.copy(alpha = 0.92f)
        val desc = stringResource(if (on) Res.string.karaoke_stop else Res.string.karaoke_start)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer { scaleX = buttonScale; scaleY = buttonScale }
                .clip(CircleShape)
                .background(bgColor)
                .border(
                    width = 0.75.dp,
                    color = Color.White.copy(alpha = if (activeHighlight) 0.55f else 0.22f),
                    shape = CircleShape,
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    onTouch()
                    haptics.play(Haptic.Tap)
                    if (!on && !unsupported) {
                        settings.setKaraokeEnabled(true)
                    }
                    if (onOpenSheet != null) {
                        onOpenSheet()
                    } else {
                        localMenuOpen = !localMenuOpen
                    }
                }
                .semantics { contentDescription = desc },
        ) {
            if (on && status == KaraokeStatus.Preparing) {
                val pct = (progress * 100f).roundToInt().coerceIn(0, 99)
                if (pct > 0) {
                    CircularProgressIndicator(
                        progress = { progress.coerceIn(0.05f, 1f) },
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = iconTint,
                        trackColor = iconTint.copy(alpha = 0.22f),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = iconTint,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.MicExternalOn,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        if (onOpenSheet == null && localMenuOpen) {
            PlayerPlatform.host.KaraokeSheet(
                onDismiss = {
                    onTouch()
                    localMenuOpen = false
                },
                onTouch = onTouch,
            )
        }
    }
}

@Composable
internal fun DefaultKaraokeSheet(
    onDismiss: () -> Unit,
    onTouch: () -> Unit,
) {
    val settings = PlayerSettings
    val on by settings.karaokeEnabled.collectAsStateWithLifecycle()
    val status by settings.karaokeStatus.collectAsStateWithLifecycle()
    val progress by settings.karaokeProgress.collectAsStateWithLifecycle()
    val engineMode by settings.karaokeEngineMode.collectAsStateWithLifecycle()
    val mix by settings.karaokeMix.collectAsStateWithLifecycle()
    val unsupported by settings.karaokeUnsupported.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val gapPx = with(density) { 10.dp.roundToPx() }
    val marginPx = with(density) { 14.dp.roundToPx() }
    val positionProvider = remember(gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = (anchorBounds.right - popupContentSize.width)
                    .coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
                val y = (anchorBounds.top - popupContentSize.height - gapPx)
                    .coerceAtLeast(marginPx)
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(140)) +
                scaleIn(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 520f),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.92f, 1f),
                ),
            exit = fadeOut(tween(100)) +
                scaleOut(
                    animationSpec = tween(100),
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.92f, 1f),
                ),
        ) {
            KaraokeGlasmioMixerCard(
                on = on,
                status = status,
                progress = progress,
                engineMode = engineMode,
                mix = mix,
                unsupported = unsupported,
                onToggle = {
                    onTouch()
                    val next = !on
                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                    settings.setKaraokeEnabled(next)
                },
                onEngineModeChange = { mode ->
                    onTouch()
                    haptics.play(Haptic.Tap)
                    settings.setKaraokeEngineMode(mode)
                },
                onLevelChange = { stem, value ->
                    onTouch()
                    if (!on && !unsupported) settings.setKaraokeEnabled(true)
                    settings.setKaraokeLevel(stem, value)
                },
                onInstrumentalChange = { value ->
                    onTouch()
                    if (!on && !unsupported) settings.setKaraokeEnabled(true)
                    settings.setKaraokeLevel(KaraokeStem.Drums, value)
                    settings.setKaraokeLevel(KaraokeStem.Bass, value)
                    settings.setKaraokeLevel(KaraokeStem.Other, value)
                },
            )
        }
    }
}

@Composable
private fun KaraokeGlasmioMixerCard(
    on: Boolean,
    status: KaraokeStatus,
    progress: Float,
    engineMode: Int,
    mix: KaraokeMix,
    unsupported: Boolean,
    onToggle: () -> Unit,
    onEngineModeChange: (Int) -> Unit,
    onLevelChange: (KaraokeStem, Float) -> Unit,
    onInstrumentalChange: (Float) -> Unit,
) {
    val cardShape = remember { RoundedCornerShape(30.dp) }
    val glassBg = remember {
        Brush.verticalGradient(
            listOf(
                Color(0xFF2E2E36).copy(alpha = 0.78f),
                Color(0xFF1A1A20).copy(alpha = 0.84f),
            ),
        )
    }
    val glassRim = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.26f),
            ),
        )
    }
    val pct = (progress * 100f).roundToInt().coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = if (on) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 260f),
        label = "karaokeSongProgress",
    )

    Column(
        modifier = Modifier
            .width(296.dp)
            .clip(cardShape)
            .background(glassBg)
            .border(width = 1.dp, brush = glassRim, shape = cardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row: Karaoke title + live separation % + Liquid Glass On/Off pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MicExternalOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "Karaoke",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val statusText = when {
                        unsupported -> stringResource(Res.string.karaoke_device_too_slow)
                        !on -> "Off"
                        status == KaraokeStatus.NotOnThisOutput -> stringResource(Res.string.karaoke_not_on_output)
                        status == KaraokeStatus.Failed -> stringResource(Res.string.karaoke_failed)
                        status == KaraokeStatus.Preparing -> if (pct > 0) "Preparing · $pct%" else stringResource(Res.string.karaoke_preparing)
                        pct >= 100 -> "Separated · 100%"
                        else -> "Separating · $pct%"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = if (unsupported) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!unsupported) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (on) Color.White else Color.White.copy(alpha = 0.14f))
                        .border(0.75.dp, Color.White.copy(alpha = if (on) 0.5f else 0.22f), CircleShape)
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (on) "On" else "Off",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) Color(0xFF141416) else Color.White,
                    )
                }
            }
        }

        // Song separation progress bar (shows how much of the song is karaoke-processed)
        if (on && !unsupported && status != KaraokeStatus.Failed && status != KaraokeStatus.NotOnThisOutput) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.70f),
                                    Color.White.copy(alpha = 0.96f),
                                ),
                            ),
                        ),
                )
            }
        }

        // Storm (4-Stem) vs ONNX (BS-RoFormer Voice-Only) mode pill switcher
        if (!unsupported) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0 to "Storm", 1 to "ONNX").forEach { (mode, label) ->
                    val selected = engineMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable { onEngineModeChange(mode) }
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color(0xFF141416) else Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
            }
        }

        // Liquid Glass stem sliders: 4 stems in Storm mode, Voice-Only (Vocals + Instrumental) in ONNX mode
        if (!unsupported) {
            if (engineMode == 1) {
                AppleMusicGlasmioStemSlider(
                    stem = KaraokeStem.Vocals,
                    value = mix[KaraokeStem.Vocals],
                    active = on,
                    onValueChange = { onLevelChange(KaraokeStem.Vocals, it) },
                )
                val instLevel = ((mix.drums + mix.bass + mix.other) / 3f).coerceIn(0f, 1f)
                AppleMusicGlasmioStemSlider(
                    stem = KaraokeStem.Other,
                    value = instLevel,
                    active = on,
                    labelOverride = "Instrumental",
                    onValueChange = onInstrumentalChange,
                )
            } else {
                val stems = remember {
                    listOf(
                        KaraokeStem.Vocals,
                        KaraokeStem.Drums,
                        KaraokeStem.Bass,
                        KaraokeStem.Other,
                    )
                }
                stems.forEach { stem ->
                    val level = mix[stem]
                    AppleMusicGlasmioStemSlider(
                        stem = stem,
                        value = level,
                        active = on,
                        onValueChange = { onLevelChange(stem, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMusicGlasmioStemSlider(
    stem: KaraokeStem,
    value: Float,
    active: Boolean,
    labelOverride: String? = null,
    onValueChange: (Float) -> Unit,
) {
    val label = labelOverride ?: stringResource(stem.labelRes)
    val haptics = rememberHaptics()
    var dragging by remember { mutableStateOf(false) }
    var dragLevel by remember { mutableFloatStateOf(value) }
    val currentValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val currentOnChange by rememberUpdatedState(onValueChange)
    val shown = if (dragging) dragLevel else currentValue

    val animatedFill by animateFloatAsState(
        targetValue = shown,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 520f),
        label = "stemFill",
    )
    val trackHeightScale by animateFloatAsState(
        targetValue = if (dragging) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "stemTrackScale",
    )
    val displayFraction = (if (dragging) shown else animatedFill).coerceIn(0f, 1f)
    var savedBeforeMute by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        haptics.play(Haptic.Tick)
                        if (currentValue > 0.02f) {
                            savedBeforeMute = currentValue
                            currentOnChange(0f)
                        } else {
                            currentOnChange(savedBeforeMute.coerceAtLeast(0.5f))
                        }
                    }
                    .padding(vertical = 1.dp),
            ) {
                Icon(
                    imageVector = stem.icon,
                    contentDescription = label,
                    tint = Color.White.copy(alpha = if (shown > 0.02f && active) 0.95f else 0.45f),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = if (active) 0.92f else 0.55f),
                )
            }
            Text(
                text = "${(displayFraction * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.65f),
            )
        }

        // Glasmio elastic iOS capsule slider bar
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(displayFraction, 0f..1f)
                    setProgress { requested ->
                        currentOnChange(requested.coerceIn(0f, 1f))
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        dragging = true
                        val initial = (down.position.x / w).coerceIn(0f, 1f)
                        dragLevel = initial
                        currentOnChange(initial)
                        haptics.play(Haptic.Tick)
                        var lastDetent = (initial * 10f).roundToInt()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                val next = (change.position.x / w).coerceIn(0f, 1f)
                                dragLevel = next
                                currentOnChange(next)
                                val detent = (next * 10f).roundToInt()
                                if (detent != lastDetent && (detent == 0 || detent == 10)) {
                                    haptics.play(Haptic.Tick)
                                }
                                lastDetent = detent
                            }
                        } finally {
                            dragging = false
                        }
                    }
                },
        ) {
            val capsule = CircleShape
            val trackBrush = remember {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.22f),
                    ),
                )
            }
            val fillBrush = remember(active) {
                if (active) {
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.78f),
                            Color.White.copy(alpha = 0.96f),
                        ),
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.44f),
                        ),
                    )
                }
            }
            val thumbBrush = remember {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color.White.copy(alpha = 0.66f),
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .graphicsLayer { scaleY = trackHeightScale }
                    .clip(capsule)
                    .background(trackBrush)
                    .border(0.75.dp, Color.White.copy(alpha = 0.24f), capsule),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(displayFraction)
                        .fillMaxHeight()
                        .clip(capsule)
                        .background(fillBrush),
                )
            }
            // Liquid Glass elastic thumb pill
            val thumbW = 26.dp
            val travelDp = (maxWidth - thumbW).coerceAtLeast(0.dp)
            val thumbScale by animateFloatAsState(
                targetValue = if (dragging) 1.24f else 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "stemThumbScale",
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = (travelDp * displayFraction).toPx()
                        scaleX = thumbScale
                        scaleY = thumbScale
                    }
                    .size(width = thumbW, height = 17.dp)
                    .clip(capsule)
                    .background(thumbBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.72f), capsule),
            )
        }
    }
}

private val KaraokeStem.labelRes: StringResource
    get() = when (this) {
        KaraokeStem.Vocals -> Res.string.karaoke_stem_vocals
        KaraokeStem.Drums -> Res.string.karaoke_stem_drums
        KaraokeStem.Bass -> Res.string.karaoke_stem_bass
        KaraokeStem.Other -> Res.string.karaoke_stem_other
    }

val KaraokeStem.icon: ImageVector
    get() = when (this) {
        KaraokeStem.Vocals -> Icons.Rounded.Mic
        KaraokeStem.Drums -> DrumIcon
        KaraokeStem.Bass -> BassIcon
        KaraokeStem.Other -> Icons.Rounded.Piano
    }

private val DrumIcon: ImageVector by lazy {
    lineIcon("KaraokeDrum") {
        moveTo(6f, 3f); lineTo(10.5f, 8.2f)
        moveTo(18f, 3f); lineTo(13.5f, 8.2f)
        moveTo(4f, 11f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 11f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 11f)
        moveTo(4f, 11f); lineTo(4f, 17f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20f, 17f)
        lineTo(20f, 11f)
    }
}

private val BassIcon: ImageVector by lazy {
    lineIcon("KaraokeBass") {
        moveTo(18.5f, 3.5f); lineTo(20.5f, 5.5f)
        moveTo(19.5f, 4.5f); lineTo(11.8f, 12.2f)
        moveTo(11.8f, 12.2f)
        curveTo(9.8f, 10.6f, 6.2f, 11.4f, 5.2f, 14.0f)
        curveTo(4.2f, 16.6f, 6.4f, 19.8f, 9.5f, 19.3f)
        curveTo(12.2f, 18.8f, 13.4f, 15.6f, 11.8f, 12.2f)
    }
}

private fun lineIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }.build()
