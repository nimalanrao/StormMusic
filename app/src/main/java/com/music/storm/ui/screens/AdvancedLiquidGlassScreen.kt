package com.music.storm.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.components.isGlassSupported
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.icons.SfIcons
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.LocalGlassContentColor
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import io.github.neoruaa.glasmio.glass.DampedDragAnimation
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.NativeControlLensStyle
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.awaitHorizontalControlGesture
import io.github.neoruaa.glasmio.glass.nativeControlLens
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCombinedBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.drawPlainBackdrop
import io.github.neoruaa.glasmio.core.swipeBackExcluded
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** Human-readable label for a Glasmio diffusion amount (0f = Clear, 0.5f = Default, 1f = Tinted). */
internal fun glassDiffusionLabel(value: Float): String {
    val d = normalizeGlassDiffusion(value)
    return when {
        abs(d - DefaultGlassDiffusion) < 0.025f -> "Default"
        d <= 0.15f -> "Clear"
        d >= 0.85f -> "Tinted"
        else -> "${(d * 100f).roundToInt()}%"
    }
}

private fun snapGlassDiffusionDetent(value: Float): Float {
    val clamped = normalizeGlassDiffusion(value)
    return if (abs(clamped - DefaultGlassDiffusion) < 0.025f) DefaultGlassDiffusion else clamped
}

/**
 * Advanced Liquid Glass tuning page with a live, interactive Glasmio preview
 * pinned at the top while every optical control scrolls independently below.
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val glassAdaptiveColor by AppSettings.glassAdaptiveColor.collectAsStateWithLifecycle()
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val glassChromaticAberration by AppSettings.glassChromaticAberration.collectAsStateWithLifecycle()
    val glassRefractionStrength by AppSettings.glassRefractionStrength.collectAsStateWithLifecycle()
    val glassBlurStrength by AppSettings.glassBlurStrength.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()

    val liquidGlassSupported = isGlassSupported()
    val glassActive = liquidGlass && liquidGlassSupported && !reduceDynamicBlur
    val haptics = rememberHaptics()

    val diffusionPresetIndex = when {
        glassDiffusion <= 0.15f -> 0
        glassDiffusion >= 0.85f -> 2
        abs(glassDiffusion - DefaultGlassDiffusion) < 0.08f -> 1
        else -> -1
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        // Pinned live Liquid Glass preview at the top — remains anchored while
        // the user scrolls and adjusts sliders/toggles underneath.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = GROUP_INSET, vertical = 10.dp),
        ) {
            PinnedLiquidGlassPreview(
                diffusionLabel = glassDiffusionLabel(glassDiffusion),
                statusLabel = when {
                    reduceDynamicBlur -> "Solid"
                    !liquidGlass || !liquidGlassSupported -> "Off"
                    else -> "Live Optics"
                },
                tintStrength = glassTintStrength,
                adaptiveColor = glassAdaptiveColor && glassActive,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        )

        // Scrollable customization controls underneath the pinned preview.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = contentPadding.calculateBottomPadding() + 28.dp),
        ) {
            val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
            val controlBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }

            SettingsGroup(
                header = "Diffusion",
                footer = "Adjusts Liquid Glass from crystal-clear refraction to frosted tinted glass. Scroll the preview above to inspect light and dark surfaces behind the glass.",
                topSpacing = 14.dp,
            ) {
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = "Glass Diffusion",
                    value = glassDiffusionLabel(glassDiffusion),
                    enabled = glassActive,
                )
                LiquidGlassDiffusionSliderRow(
                    value = glassDiffusion,
                    onValueChange = { next ->
                        val prevDetent = abs(glassDiffusion - DefaultGlassDiffusion) < 0.001f
                        val nowDetent = abs(next - DefaultGlassDiffusion) < 0.001f
                        if (!prevDetent && nowDetent) {
                            haptics.play(Haptic.Tap)
                        }
                        AppSettings.setGlassDiffusion(next)
                    },
                    enabled = glassActive,
                    backdrop = controlBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 10.dp),
                )
                SegmentedControl(
                    options = listOf("Clear", "Default", "Tinted"),
                    selectedIndex = diffusionPresetIndex,
                    onSelect = { idx ->
                        val target = when (idx) {
                            0 -> 0f
                            1 -> DefaultGlassDiffusion
                            else -> 1f
                        }
                        AppSettings.setGlassDiffusion(target)
                    },
                    enabled = glassActive,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }

            SettingsGroup(
                header = "Optics",
                footer = "Fine-tune real-time AGSL lens dispersion, refraction displacement, frost blur, and surface tint. At 100%, every control matches stock Liquid Glass.",
            ) {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = stringResource(R.string.liquid_glass),
                    subtitle = stringResource(
                        if (liquidGlassSupported) R.string.liquid_glass_subtitle
                        else R.string.liquid_glass_unavailable,
                    ),
                    enabled = liquidGlassSupported,
                    trailing = {
                        IosSwitch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = liquidGlassSupported,
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = "Chromatic Aberration",
                    subtitle = "Prismatic RGB dispersion along refracted glass edges",
                    value = "${(glassChromaticAberration * 100f).roundToInt()}%",
                    enabled = glassActive,
                )
                GlasmioSlider(
                    value = glassChromaticAberration.coerceIn(
                        AppSettings.MIN_GLASS_CHROMATIC_ABERRATION,
                        AppSettings.MAX_GLASS_CHROMATIC_ABERRATION,
                    ),
                    onValueChange = AppSettings::setGlassChromaticAberration,
                    valueRange = AppSettings.MIN_GLASS_CHROMATIC_ABERRATION..AppSettings.MAX_GLASS_CHROMATIC_ABERRATION,
                    enabled = glassActive,
                    backdrop = controlBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Tune,
                    title = "Refraction Strength",
                    subtitle = "Controls the optical lens bend at glass borders",
                    value = "${(glassRefractionStrength * 100f).roundToInt()}%",
                    enabled = glassActive,
                )
                GlasmioSlider(
                    value = glassRefractionStrength.coerceIn(
                        AppSettings.MIN_GLASS_REFRACTION_STRENGTH,
                        AppSettings.MAX_GLASS_REFRACTION_STRENGTH,
                    ),
                    onValueChange = AppSettings::setGlassRefractionStrength,
                    valueRange = AppSettings.MIN_GLASS_REFRACTION_STRENGTH..AppSettings.MAX_GLASS_REFRACTION_STRENGTH,
                    enabled = glassActive,
                    backdrop = controlBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = "Blur Intensity",
                    subtitle = "Scales the backdrop frost radius inside glass surfaces",
                    value = "${(glassBlurStrength * 100f).roundToInt()}%",
                    enabled = glassActive,
                )
                GlasmioSlider(
                    value = glassBlurStrength.coerceIn(
                        AppSettings.MIN_GLASS_BLUR_STRENGTH,
                        AppSettings.MAX_GLASS_BLUR_STRENGTH,
                    ),
                    onValueChange = AppSettings::setGlassBlurStrength,
                    valueRange = AppSettings.MIN_GLASS_BLUR_STRENGTH..AppSettings.MAX_GLASS_BLUR_STRENGTH,
                    enabled = glassActive,
                    backdrop = controlBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = "Surface Tint",
                    subtitle = "Controls the opacity of the translucent glass fill",
                    value = "${(glassTintStrength * 100f).roundToInt()}%",
                    enabled = glassActive,
                )
                GlasmioSlider(
                    value = glassTintStrength.coerceIn(
                        AppSettings.MIN_GLASS_TINT_STRENGTH,
                        AppSettings.MAX_GLASS_TINT_STRENGTH,
                    ),
                    onValueChange = AppSettings::setGlassTintStrength,
                    valueRange = AppSettings.MIN_GLASS_TINT_STRENGTH..AppSettings.MAX_GLASS_TINT_STRENGTH,
                    enabled = glassActive,
                    backdrop = controlBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Brightness,
                    title = "Adaptive Polarity",
                    subtitle = "Automatically adapts glass light and dark tone to the artwork or surface behind it",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = glassAdaptiveColor,
                            onCheckedChange = AppSettings::setGlassAdaptiveColor,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setGlassAdaptiveColor(!glassAdaptiveColor) },
                )
            }

            SettingsGroup(header = "Effects & Accessibility") {
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = stringResource(R.string.progressive_blur),
                    subtitle = "Softly blurs content scrolling beneath the status bar and top controls",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = progressiveBlur,
                            onCheckedChange = AppSettings::setProgressiveBlur,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setProgressiveBlur(!progressiveBlur) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.BlurOff,
                    title = stringResource(R.string.reduce_dynamic_blur),
                    subtitle = stringResource(R.string.reduce_dynamic_blur_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = reduceDynamicBlur,
                            onCheckedChange = AppSettings::setReduceDynamicBlur,
                        )
                    },
                    onClick = { AppSettings.setReduceDynamicBlur(!reduceDynamicBlur) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Appearance,
                    title = stringResource(R.string.disable_blend_effects),
                    subtitle = stringResource(R.string.disable_blend_effects_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = disableBlendEffects,
                            onCheckedChange = AppSettings::setDisableBlendEffects,
                        )
                    },
                    onClick = { AppSettings.setDisableBlendEffects(!disableBlendEffects) },
                )
            }

            SettingsGroup {
                DestructiveRow(
                    label = "Reset Liquid Glass Defaults",
                    onClick = {
                        haptics.play(Haptic.Tap)
                        AppSettings.resetAdvancedLiquidGlass()
                    },
                )
            }
        }
    }
}

/**
 * Interactive pinned Liquid Glass preview inspired directly by Glasmio's
 * LiquidGlassDemo: scrollable high-contrast light/dark/chromatic Storm artwork
 * underneath floating RegularMedium and Clear [GlassSurface] pills.
 */
@Composable
private fun PinnedLiquidGlassPreview(
    diffusionLabel: String,
    statusLabel: String,
    tintStrength: Float,
    adaptiveColor: Boolean,
) {
    val colors = LocalGlassColors.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    var userInteracted by remember { mutableStateOf(false) }

    val demoPeekPx = with(density) { 64.dp.roundToPx() }
    LaunchedEffect(Unit) {
        delay(900L)
        if (!userInteracted && scrollState.maxValue > 0) {
            scrollState.animateScrollTo(
                demoPeekPx.coerceAtMost(scrollState.maxValue),
                tween(durationMillis = 760, easing = CubicBezierEasing(0.33f, 0f, 0.2f, 1f)),
            )
            delay(750L)
            if (!userInteracted) {
                scrollState.animateScrollTo(
                    0,
                    tween(durationMillis = 760, easing = CubicBezierEasing(0.33f, 0f, 0.2f, 1f)),
                )
            }
        }
    }

    val previewShape = ContinuousRoundedRectangle(26.dp)
    val cardBackground = if (colors.isDark) Color(0xFF141418) else Color(0xFFF5F6FA)

    // When the user tunes Surface Tint away from 100%, reflect it directly in the
    // preview pills' material tint overlay so every drag frame updates visibly.
    val tintOverlayColor: Color? = when {
        tintStrength > 1.02f -> {
            val extra = ((tintStrength - 1f) / (AppSettings.MAX_GLASS_TINT_STRENGTH - 1f)).coerceIn(0f, 1f)
            val base = if (colors.isDark) Color(0xFF18181C) else Color.White
            base.copy(alpha = extra * 0.42f)
        }
        else -> null
    }
    val tintAlphaMultiplier = tintStrength.coerceIn(
        AppSettings.MIN_GLASS_TINT_STRENGTH,
        AppSettings.MAX_GLASS_TINT_STRENGTH,
    )

    GlasmioBackdropHost(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(previewShape)
            .background(cardBackground)
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), previewShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    userInteracted = true
                }
            },
        sampledContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .background(cardBackground),
            ) {
                // 1. Vibrant Storm chromatic hero banner (shows refraction + edge dispersion)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0B1026),
                                    Color(0xFF3E1C7A),
                                    Color(0xFFD92B6B),
                                    Color(0xFFFF8A3D),
                                ),
                            ),
                        ),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        // Luminous overlapping geometric discs & waveform lines so refraction warps crisply
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xCC38E8FF), Color.Transparent),
                                center = Offset(size.width * 0.22f, size.height * 0.34f),
                                radius = size.minDimension * 0.55f,
                            ),
                            radius = size.minDimension * 0.55f,
                            center = Offset(size.width * 0.22f, size.height * 0.34f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xCCFFE066), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.26f),
                                radius = size.minDimension * 0.48f,
                            ),
                            radius = size.minDimension * 0.48f,
                            center = Offset(size.width * 0.78f, size.height * 0.26f),
                        )
                        val barCount = 26
                        val step = size.width / barCount
                        for (i in 0 until barCount) {
                            val t = i.toFloat() / barCount
                            val barH = size.height * (0.16f + 0.36f * abs(kotlin.math.sin(t * 9.5f)))
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.22f),
                                topLeft = Offset(i * step + step * 0.25f, size.height - barH),
                                size = Size(step * 0.48f, barH),
                                cornerRadius = CornerRadius(step * 0.24f),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = "STORM LIQUID GLASS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Drag preview to test optics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }

                // 2. High-contrast BRIGHT editorial band (showcases Adaptive Light polarity & Tinted legibility)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF6F7FB))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Bright Surface Check",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111114),
                    )
                    Text(
                        text = "Scroll this bright card beneath the floating pills to verify contrast, diffusion frost, and adaptive glass polarity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A4A52),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            Color(0xFFFF3B5C) to "Pulse",
                            Color(0xFF00A8FF) to "Clear",
                            Color(0xFF30D158) to "Studio",
                            Color(0xFFFFB300) to "Warm",
                        ).forEach { (swatch, label) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(swatch),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // 3. Deep OBSIDIAN editorial band (showcases Dark refraction & chromatic sheen)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0B0C12), Color(0xFF1A1230), Color(0xFF08090D)),
                            ),
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Deep Night Contrast",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "Edge highlights and specular rims stay crisp over deep dark album artwork.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF00E5FF),
                                        Color(0xFF7C4DFF),
                                        Color(0xFFFF2E93),
                                        Color(0xFFFFAB00),
                                    ),
                                ),
                            ),
                    )
                    Spacer(Modifier.height(48.dp))
                }
            }
        },
        overlayContent = {
            // Top floating iOS 27 Glass toolbar (Glasmio RegularMedium material)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSurface(
                    modifier = Modifier.height(40.dp),
                    shape = Capsule(),
                    material = NavigationGlassMaterial.RegularMedium,
                    navigationSurfaceColor = tintOverlayColor,
                    navigationSurfaceAlphaMultiplier = tintAlphaMultiplier,
                    onClick = {},
                ) {
                    val fg = LocalGlassContentColor.current ?: colors.content
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = SfIcons.Share,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(17.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                GlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    material = NavigationGlassMaterial.RegularMedium,
                    navigationSurfaceColor = tintOverlayColor,
                    navigationSurfaceAlphaMultiplier = tintAlphaMultiplier,
                    onClick = {},
                ) {
                    val fg = LocalGlassContentColor.current ?: colors.content
                    Icon(
                        imageVector = SfIcons.Album,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(17.dp),
                    )
                }
                GlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = Capsule(),
                    material = NavigationGlassMaterial.RegularMedium,
                    navigationSurfaceColor = tintOverlayColor,
                    navigationSurfaceAlphaMultiplier = tintAlphaMultiplier,
                    contentAlignment = Alignment.CenterStart,
                    onClick = {},
                ) {
                    val fg = LocalGlassContentColor.current ?: colors.content
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = fg.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$diffusionLabel · $statusLabel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom floating Clear-glass mini-bar pill so both Regular & Clear recipes preview live
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .height(44.dp),
                shape = Capsule(),
                material = NavigationGlassMaterial.Clear,
                navigationSurfaceColor = tintOverlayColor,
                navigationSurfaceAlphaMultiplier = tintAlphaMultiplier,
                contentAlignment = Alignment.CenterStart,
                onClick = {},
            ) {
                val fg = LocalGlassContentColor.current ?: colors.content
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = SfIcons.MusicNote,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (adaptiveColor) "Clear Glass · Adaptive" else "Clear Glass Pill",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = SfIcons.Play,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
    )
}

/**
 * Glasmio's 3-detent Clear ↔ Default ↔ Tinted diffusion slider row with
 * clear and tinted overlapping-pane glyphs, adapted from Glasmio's LiquidGlassDemo.
 */
@Composable
private fun LiquidGlassDiffusionSliderRow(
    value: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button) { onValueChange(0f) },
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassGlyph(
                tinted = false,
                tint = colors.secondaryContent,
                modifier = Modifier.size(22.dp),
            )
        }
        LiquidGlassDiffusionSlider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            backdrop = backdrop,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button) { onValueChange(1f) },
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassGlyph(
                tinted = true,
                tint = colors.secondaryContent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun LiquidGlassGlyph(
    tinted: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val paneSize = Size(w * 0.66f, h * 0.66f)
        val corner = CornerRadius(w * 0.18f, h * 0.18f)
        val stroke = Stroke(width = 1.5.dp.toPx())
        val backTopLeft = Offset(0f, 0f)
        val frontTopLeft = Offset(w - paneSize.width, h - paneSize.height)
        if (tinted) {
            drawRoundRect(
                color = tint.copy(alpha = 0.45f),
                topLeft = backTopLeft,
                size = paneSize,
                cornerRadius = corner,
            )
            drawRoundRect(
                color = tint.copy(alpha = 0.88f),
                topLeft = frontTopLeft,
                size = paneSize,
                cornerRadius = corner,
            )
        } else {
            drawRoundRect(
                color = tint.copy(alpha = 0.55f),
                topLeft = backTopLeft,
                size = paneSize,
                cornerRadius = corner,
                style = stroke,
            )
            drawRoundRect(
                color = tint,
                topLeft = frontTopLeft,
                size = paneSize,
                cornerRadius = corner,
                style = stroke,
            )
        }
    }
}

@Composable
private fun LiquidGlassDiffusionSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val light = !colors.isDark
    val track = (if (light) {
        Color(0xFF787878).copy(alpha = 0.20f)
    } else {
        Color(0xFF787880).copy(alpha = 0.36f)
    }).let {
        if (appearance.reduceTransparency) it.compositeOver(colors.elevatedBackground) else it
    }
    val detentColor = colors.secondaryContent.copy(alpha = 0.65f)
    val trackBackdrop = rememberLayerBackdrop()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentValue by rememberUpdatedState(normalizeGlassDiffusion(value))
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var dragValue by remember(enabled) { mutableFloatStateOf(currentValue) }
    var dragging by remember(enabled) { mutableStateOf(false) }
    val displayedValue = if (dragging) dragValue else currentValue
    val animatedValue by animateFloatAsState(
        targetValue = displayedValue,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "diffusionSliderValue",
    )
    val visualFraction = if (dragging) dragValue else animatedValue
    val updateValue by rememberUpdatedState<(Float) -> Unit> { next ->
        val target = snapGlassDiffusionDetent(next)
        val previous = if (dragging) dragValue else currentValue
        if (dragging) dragValue = target
        if (target != previous) currentOnValueChange(target)
    }

    BoxWithConstraints(
        modifier
            .swipeBackExcluded(enabled)
            .fillMaxWidth()
            .height(48.dp)
            .progressSemantics(displayedValue, 0f..1f)
            .semantics {
                if (!enabled) disabled()
                setProgress { requested ->
                    if (!enabled || !requested.isFinite()) false else {
                        val target = normalizeGlassDiffusion(requested)
                        if (target == displayedValue) false else {
                            updateValue(target)
                            true
                        }
                    }
                }
            }
            .onKeyEvent { event ->
                if (!currentEnabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = when (event.key) {
                    Key.DirectionLeft -> (displayedValue - 0.05f).coerceIn(0f, 1f)
                    Key.DirectionRight -> (displayedValue + 0.05f).coerceIn(0f, 1f)
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                if (next == displayedValue) false else {
                    currentOnValueChange(next)
                    true
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val trackWidth = constraints.maxWidth
        val thumbWidthPx = with(density) { 37.dp.toPx() }
        val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val currentTrackWidth by rememberUpdatedState(trackWidth)
        val currentThumbWidth by rememberUpdatedState(thumbWidthPx)
        val currentLtr by rememberUpdatedState(ltr)
        val scope = rememberCoroutineScope()
        val animation = remember(scope, enabled) {
            DampedDragAnimation(
                animationScope = scope,
                initialValue = currentValue,
                valueRange = 0f..1f,
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {},
                onDragStopped = {},
                onDrag = { _, _ -> },
                lensStyle = NativeControlLensStyle.SliderThumb,
            )
        }
        val updateFromPosition by rememberUpdatedState<(Float) -> Unit> { x ->
            val fraction = ((x - currentThumbWidth / 2f) /
                (currentTrackWidth - currentThumbWidth).coerceAtLeast(1f)).coerceIn(0f, 1f)
            updateValue(if (currentLtr) fraction else 1f - fraction)
        }
        val finishGesture by rememberUpdatedState {
            dragging = false
            animation.release()
        }
        val thumbBackdrop = rememberCombinedBackdrop(backdrop, trackBackdrop)
        val thumbGlassModifier = remember(thumbBackdrop, animation, appearance, colors.isDark, colors.accent) {
            Modifier.drawPlainBackdrop(
                backdrop = if (appearance.usesRefraction) thumbBackdrop else emptyBackdrop(),
                shape = { Capsule() },
                effects = {
                    if (appearance.usesRefraction) {
                        nativeControlLens(
                            style = NativeControlLensStyle.SliderThumb,
                            liftProgress = animation.pressProgress,
                            isDark = colors.isDark,
                            tint = colors.accent,
                        )
                    }
                },
                onDrawSurface = {
                    if (!appearance.usesRefraction) {
                        drawRect(Color.White)
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.12f),
                            cornerRadius = CornerRadius(size.height / 2f),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                },
            )
        }

        // 3 detent dots at Clear (0.0), Default (0.5), Tinted (1.0)
        Canvas(Modifier.fillMaxSize()) {
            val dotRadius = 1.5.dp.toPx()
            val dotY = size.height * 0.5f + 11.dp.toPx()
            val travel = (size.width - thumbWidthPx).coerceAtLeast(0f)
            listOf(0f, 0.5f, 1f).forEach { detent ->
                val f = if (ltr) detent else 1f - detent
                val dotX = thumbWidthPx * 0.5f + travel * f
                drawCircle(
                    color = detentColor,
                    radius = dotRadius,
                    center = Offset(dotX, dotY),
                )
            }
        }

        Box(
            Modifier
                .then(if (appearance.usesRefraction) Modifier.layerBackdrop(trackBackdrop, reuseContent = true) else Modifier)
                .fillMaxWidth(),
        ) {
            Box(
                Modifier
                    .clip(Capsule())
                    .background(track)
                    .height(6.dp)
                    .fillMaxWidth(),
            )
        }

        Box(
            Modifier
                .graphicsLayer {
                    translationX = (trackWidth - size.width).coerceAtLeast(0f) * visualFraction * if (ltr) 1f else -1f
                    alpha = if (enabled) 1f else 0.45f
                }
                .size(width = 37.dp, height = 24.dp)
                .layout { measurable, constraints ->
                    val restingW = constraints.maxWidth
                    val restingH = constraints.maxHeight
                    val progress = if (appearance.usesRefraction) animation.pressProgress else 0f
                    val width = (restingW * (1f + 0.55f * progress)).fastRoundToInt().coerceAtLeast(1)
                    val height = (restingH * (1f + 0.55f * progress)).fastRoundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(restingW, restingH) {
                        placeable.place((restingW - width) / 2, (restingH - height) / 2)
                    }
                }
                .then(thumbGlassModifier),
        )

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(enabled, animation) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        animation.press()
                        try {
                            awaitHorizontalControlGesture(
                                down,
                                onTap = { up -> updateFromPosition(up.position.x) },
                                onDrag = { _, position, _ ->
                                    if (!dragging) {
                                        dragValue = currentValue
                                        dragging = true
                                    }
                                    updateFromPosition(position.x)
                                },
                            )
                        } finally {
                            if (dragging) finishGesture() else animation.release()
                        }
                    }
                },
        )
    }
}
