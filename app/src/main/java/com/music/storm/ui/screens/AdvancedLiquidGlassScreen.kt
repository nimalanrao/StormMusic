package com.music.storm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.capsule.ContinuousRoundedRectangle
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.ConvxGlassStyle
import com.music.storm.data.settings.TopBarBlurStyle
import com.music.storm.ui.components.IosColorPickerDialog
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.components.convxglass.GlassEffectConfig
import com.music.storm.ui.components.convxglass.GlassTintTokens
import com.music.storm.ui.components.convxglass.LocalConvxAppBackdrop
import com.music.storm.ui.components.convxglass.backdrop.backdrops.layerBackdrop
import com.music.storm.ui.components.convxglass.backdrop.backdrops.rememberLayerBackdrop
import com.music.storm.ui.components.convxglass.convxLiquidGlass
import com.music.storm.ui.components.convxglass.isConvxGlassSupported
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.icons.LiquidGlassIcons
import com.music.storm.ui.icons.SfIcons
import com.music.storm.ui.icons.StormIcons
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlin.math.abs
import kotlin.math.roundToInt

/** Human-readable label for a glass diffusion/style value. */
internal fun glassDiffusionLabel(value: Float): String {
    val d = normalizeGlassDiffusion(value)
    return when {
        abs(d - DefaultGlassDiffusion) < 0.025f -> "Default"
        d <= 0.15f -> "Clear"
        d >= 0.85f -> "Tinted"
        else -> "${(d * 100f).roundToInt()}%"
    }
}

private data class DemoTrack(
    val title: String,
    val artist: String,
    val coverUrl: String,
    val accent: Color,
)

/** Curated album covers & tracks for the scroll-isolated Refraction Test. */
private val RefractionTestTracks = listOf(
    DemoTrack(
        title = "Get Lucky (feat. Pharrell Williams)",
        artist = "Daft Punk · Random Access Memories",
        coverUrl = "https://i.ytimg.com/vi/5NV6Rdv1a3I/hqdefault.jpg",
        accent = Color(0xFFFF9F0A),
    ),
    DemoTrack(
        title = "Blinding Lights",
        artist = "The Weeknd · After Hours",
        coverUrl = "https://i.ytimg.com/vi/4NRXx6U8ABQ/hqdefault.jpg",
        accent = Color(0xFFFF3B30),
    ),
    DemoTrack(
        title = "The Less I Know The Better",
        artist = "Tame Impala · Currents",
        coverUrl = "https://i.ytimg.com/vi/sBzrzS1Ag_g/hqdefault.jpg",
        accent = Color(0xFF8E44AD),
    ),
    DemoTrack(
        title = "Midnight City",
        artist = "M83 · Hurry Up, We're Dreaming",
        coverUrl = "https://i.ytimg.com/vi/dX3k_QDnzHE/hqdefault.jpg",
        accent = Color(0xFF32ADE6),
    ),
    DemoTrack(
        title = "Pink + White",
        artist = "Frank Ocean · Blonde",
        coverUrl = "https://i.ytimg.com/vi/uzS3WG6__G4/hqdefault.jpg",
        accent = Color(0xFF34C759),
    ),
    DemoTrack(
        title = "Starboy (feat. Daft Punk)",
        artist = "The Weeknd · Starboy",
        coverUrl = "https://i.ytimg.com/vi/34Na4j8AVgA/hqdefault.jpg",
        accent = Color(0xFFD92B6B),
    ),
)

@Composable
private fun ColorSwatch(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), CircleShape),
    )
}

/**
 * 1:1 Convx Liquid Glass customization screen using Glasmio Liquid Glass sliders,
 * iOS 3-tab Color Picker, distinct iOS icons, unified Mini Player + Nav Bar presets,
 * customizable basic Progressive Blur, and a scroll-isolated Rickroll Refraction Test.
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") artworkUrl: String? = null,
) {
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val progressiveBlurDepth by AppSettings.progressiveBlurDepth.collectAsStateWithLifecycle()

    val vibrancy by AppSettings.convxGlassVibrancy.collectAsStateWithLifecycle()
    val blurRadius by AppSettings.convxGlassBlurRadius.collectAsStateWithLifecycle()
    val menuResolution by AppSettings.convxMenuBackdropResolution.collectAsStateWithLifecycle()
    val lensHeight by AppSettings.convxGlassLensHeight.collectAsStateWithLifecycle()
    val lensAmount by AppSettings.convxGlassLensAmount.collectAsStateWithLifecycle()
    val chromaticAberration by AppSettings.convxGlassChromaticAberration.collectAsStateWithLifecycle()
    val depthEffect by AppSettings.convxGlassDepthEffect.collectAsStateWithLifecycle()
    val surfaceTintInt by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()
    val surfaceOpacity by AppSettings.convxGlassSurfaceOpacity.collectAsStateWithLifecycle()
    val glassStyle by AppSettings.convxGlassStyle.collectAsStateWithLifecycle()
    val puckColorInt by AppSettings.convxGlassPuckColor.collectAsStateWithLifecycle()
    val puckOpacity by AppSettings.convxGlassPuckOpacity.collectAsStateWithLifecycle()
    val highlightColorInt by AppSettings.convxGlassHighlightColor.collectAsStateWithLifecycle()
    val highlightOpacity by AppSettings.convxGlassHighlightOpacity.collectAsStateWithLifecycle()
    val adaptiveContrast by AppSettings.convxGlassAdaptiveContrast.collectAsStateWithLifecycle()
    val textColorInt by AppSettings.convxGlassTextColor.collectAsStateWithLifecycle()
    val miniPlayerEnabled by AppSettings.convxGlassMiniPlayerEnabled.collectAsStateWithLifecycle()
    val navBarEnabled by AppSettings.convxGlassNavBarEnabled.collectAsStateWithLifecycle()
    val sidePanelEnabled by AppSettings.convxGlassSidePanelEnabled.collectAsStateWithLifecycle()
    val sidePanelVibrancy by AppSettings.convxGlassSidePanelVibrancy.collectAsStateWithLifecycle()
    val sidePanelBlurRadius by AppSettings.convxGlassSidePanelBlurRadius.collectAsStateWithLifecycle()
    val sidePanelLensHeight by AppSettings.convxGlassSidePanelLensHeight.collectAsStateWithLifecycle()
    val sidePanelLensAmount by AppSettings.convxGlassSidePanelLensAmount.collectAsStateWithLifecycle()
    val sidePanelColorInt by AppSettings.convxGlassSidePanelColor.collectAsStateWithLifecycle()
    val sidePanelSurfaceOpacity by AppSettings.convxGlassSidePanelSurfaceOpacity.collectAsStateWithLifecycle()
    val sidePanelTextColorInt by AppSettings.convxGlassSidePanelTextColor.collectAsStateWithLifecycle()
    val topBarBlurStyle by AppSettings.topBarBlurStyle.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val glassSupported = isConvxGlassSupported()
    val glassActive = liquidGlass && glassSupported && !reduceDynamicBlur
    val haptics = rememberHaptics()

    val adaptiveTintColor = if (isDark) GlassTintTokens.DefaultSurfaceDark else GlassTintTokens.DefaultSurfaceLight
    val surfaceTintColor = if (surfaceTintInt == 0) adaptiveTintColor else Color(surfaceTintInt)
    val puckColor = if (puckColorInt == 0) {
        if (isDark) GlassTintTokens.DefaultPuckDark else GlassTintTokens.DefaultPuckLight
    } else Color(puckColorInt)
    val highlightColor = if (highlightColorInt == 0) {
        if (isDark) GlassTintTokens.DefaultHighlightDark else GlassTintTokens.DefaultHighlightLight
    } else Color(highlightColorInt)
    val adaptiveTextColor = if (isDark) Color.White else Color(0xFF1A1A1A)
    val textColor = if (textColorInt == 0) adaptiveTextColor else Color(textColorInt)
    val sidePanelTintColor = if (sidePanelColorInt == 0) adaptiveTintColor else Color(sidePanelColorInt)
    val sidePanelTextColor = if (sidePanelTextColorInt == 0) adaptiveTextColor else Color(sidePanelTextColorInt)

    val previewConfig = remember(
        glassActive, vibrancy, blurRadius, lensHeight, lensAmount, chromaticAberration, depthEffect,
        surfaceTintColor, surfaceOpacity, highlightColorInt, highlightOpacity, glassStyle,
        puckColorInt, puckOpacity, adaptiveContrast, textColor, miniPlayerEnabled, navBarEnabled,
    ) {
        GlassEffectConfig(
            globalEnabled = glassActive,
            vibrancy = vibrancy,
            blurRadius = blurRadius,
            lensHeight = lensHeight,
            lensAmount = lensAmount,
            chromaticAberration = chromaticAberration,
            depthEffect = depthEffect,
            surfaceTintColor = surfaceTintColor,
            surfaceOpacity = surfaceOpacity,
            highlightColor = if (highlightColorInt == 0) Color.Unspecified else Color(highlightColorInt),
            highlightOpacity = highlightOpacity,
            style = glassStyle,
            puckColor = if (puckColorInt == 0) Color.Unspecified else Color(puckColorInt),
            puckOpacity = puckOpacity,
            adaptiveContrast = adaptiveContrast,
            textColor = textColor,
            miniPlayerEnabled = miniPlayerEnabled,
            navBarEnabled = navBarEnabled,
        )
    }

    var activeColorPicker by remember { mutableStateOf<GlassColorTarget?>(null) }

    // 4 clean presets: Liquid (1:1 Convx Liquid Glass), Blur, Transparent, Crystal
    val selectedPresetIndex = when {
        glassStyle == ConvxGlassStyle.BLUR -> 1
        glassStyle == ConvxGlassStyle.TRANSPARENT -> 2
        glassStyle == ConvxGlassStyle.LIQUID && blurRadius <= 1.2f && surfaceOpacity <= 0.25f -> 3
        else -> 0
    }

    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceBg) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        // Pinned scroll-isolated Rickroll Refraction Test preview (no Blur Strength slider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = GROUP_INSET, vertical = 10.dp),
        ) {
            RefractionTestPreview(config = previewConfig)
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = contentPadding.calculateBottomPadding() + 28.dp),
        ) {
            // Engine & Unified Presets (applied simultaneously to Mini Player + Bottom Nav Bar)
            SettingsGroup(
                header = "Liquid Glass Presets",
                footer = "Powered by Convx's single-layer pooled AGSL engine. Presets apply to both the Mini Player and Bottom Navigation Bar simultaneously.",
                topSpacing = 14.dp,
            ) {
                SettingsRow(
                    icon = LiquidGlassIcons.LiquidDrop,
                    title = stringResource(R.string.liquid_glass),
                    subtitle = stringResource(
                        if (glassSupported) R.string.liquid_glass_subtitle
                        else R.string.liquid_glass_unavailable,
                    ),
                    enabled = glassSupported,
                    trailing = {
                        IosSwitch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = glassSupported,
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.PresetPanes,
                    title = "Preset",
                    subtitle = "1:1 Convx Liquid, frosted Blur, Translucent, or Crystal clear",
                    value = when (selectedPresetIndex) {
                        0 -> "Liquid"
                        1 -> "Blur"
                        2 -> "Transparent"
                        else -> "Crystal"
                    },
                    enabled = glassActive,
                )
                SegmentedControl(
                    options = listOf("Liquid", "Blur", "Transparent", "Crystal"),
                    selectedIndex = selectedPresetIndex,
                    onSelect = { idx ->
                        haptics.play(Haptic.Tap)
                        when (idx) {
                            // 1:1 Convx Liquid Glass default preset
                            0 -> {
                                AppSettings.setConvxGlassStyle(ConvxGlassStyle.LIQUID)
                                AppSettings.setConvxGlassVibrancy(2.0f)
                                AppSettings.setConvxGlassBlurRadius(3f)
                                AppSettings.setConvxGlassLensHeight(0.60f)
                                AppSettings.setConvxGlassLensAmount(0.69f)
                                AppSettings.setConvxGlassSurfaceOpacity(0.50f)
                                AppSettings.setConvxGlassHighlightOpacity(0.33f)
                            }
                            // Pure Frosted Blur preset
                            1 -> {
                                AppSettings.setConvxGlassStyle(ConvxGlassStyle.BLUR)
                                AppSettings.setConvxGlassVibrancy(1.4f)
                                AppSettings.setConvxGlassBlurRadius(14f)
                                AppSettings.setConvxGlassSurfaceOpacity(0.55f)
                            }
                            // Lightweight Transparent tint preset
                            2 -> {
                                AppSettings.setConvxGlassStyle(ConvxGlassStyle.TRANSPARENT)
                                AppSettings.setConvxGlassSurfaceOpacity(0.68f)
                            }
                            // Crystal Clear Refractive Liquid preset
                            else -> {
                                AppSettings.setConvxGlassStyle(ConvxGlassStyle.LIQUID)
                                AppSettings.setConvxGlassVibrancy(2.0f)
                                AppSettings.setConvxGlassBlurRadius(0.8f)
                                AppSettings.setConvxGlassLensHeight(0.85f)
                                AppSettings.setConvxGlassLensAmount(0.95f)
                                AppSettings.setConvxGlassSurfaceOpacity(0.18f)
                                AppSettings.setConvxGlassHighlightOpacity(0.55f)
                            }
                        }
                    },
                    enabled = glassActive,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
            }

            // Effects section (all Glasmio Liquid Glass sliders + unique iOS icons)
            SettingsGroup(
                header = "Effects",
                footer = "Fine-tune vibrancy, backdrop blur radius, menu resolution, and optical lens geometry.",
            ) {
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.Vibrancy,
                    title = "Vibrancy",
                    subtitle = "Color saturation boost through glass",
                    valueText = "%.2f".format(vibrancy),
                    value = vibrancy,
                    valueRange = 0f..2f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassVibrancy,
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.BlurRadius,
                    title = "Blur Radius",
                    subtitle = "Backdrop Gaussian frost radius",
                    valueText = "${blurRadius.roundToInt()} dp",
                    value = blurRadius,
                    valueRange = 0f..100f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassBlurRadius,
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.ResolutionGrid,
                    title = "Menu Backdrop Resolution",
                    subtitle = "Capture scale for floating glass menus",
                    valueText = "${(menuResolution * 100).roundToInt()}%",
                    value = menuResolution,
                    valueRange = 0.3f..1.0f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxMenuBackdropResolution,
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.LensHeight,
                    title = "Lens Height",
                    subtitle = "Thickness of the refractive liquid rim",
                    valueText = "%.2f".format(lensHeight),
                    value = lensHeight,
                    valueRange = 0f..2f,
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassLensHeight,
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.LensRefraction,
                    title = "Lens Amount",
                    subtitle = "Optical refraction strength along edges",
                    valueText = "%.2f".format(lensAmount),
                    value = lensAmount,
                    valueRange = 0f..2f,
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassLensAmount,
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.ChromaticPrism,
                    title = "Chromatic Aberration",
                    subtitle = "Prismatic RGB dispersion along refracted borders",
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    trailing = {
                        IosSwitch(
                            checked = chromaticAberration,
                            onCheckedChange = AppSettings::setConvxGlassChromaticAberration,
                            enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassChromaticAberration(!chromaticAberration) },
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.DepthLayers,
                    title = "Depth Effect",
                    subtitle = "Radial spherical lens magnification",
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    trailing = {
                        IosSwitch(
                            checked = depthEffect,
                            onCheckedChange = AppSettings::setConvxGlassDepthEffect,
                            enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassDepthEffect(!depthEffect) },
                )
            }

            // Appearance section (iOS Color Picker + Glasmio Sliders + unique iOS icons)
            SettingsGroup(header = "Appearance") {
                SettingsRow(
                    icon = LiquidGlassIcons.ColorSwatchIcon,
                    title = "Surface Tint Color",
                    subtitle = if (surfaceTintInt == 0) "Adaptive theme tint" else "Custom tint",
                    enabled = glassActive,
                    trailing = { ColorSwatch(surfaceTintColor) },
                    onClick = { activeColorPicker = GlassColorTarget.SURFACE_TINT },
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.OpacityChecker,
                    title = "Surface Opacity",
                    subtitle = "Opacity of the tinted glass fill",
                    valueText = "${(surfaceOpacity * 100).roundToInt()}%",
                    value = surfaceOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassSurfaceOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.SelectionPuck,
                    title = "Selection Puck Color",
                    subtitle = if (puckColorInt == 0) "Adaptive puck wash" else "Custom puck color",
                    enabled = glassActive,
                    trailing = { ColorSwatch(puckColor) },
                    onClick = { activeColorPicker = GlassColorTarget.PUCK_COLOR },
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.OpacityChecker,
                    title = "Selection Puck Opacity",
                    subtitle = "Wash opacity for active tab pill",
                    valueText = "${(puckOpacity * 100).roundToInt()}%",
                    value = puckOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassPuckOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.SpecularRim,
                    title = "Highlight Rim Color",
                    subtitle = if (highlightColorInt == 0) "Adaptive specular rim" else "Custom rim color",
                    enabled = glassActive,
                    trailing = { ColorSwatch(highlightColor) },
                    onClick = { activeColorPicker = GlassColorTarget.HIGHLIGHT_COLOR },
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.SpecularRim,
                    title = "Highlight Rim Opacity",
                    subtitle = "Intensity of the edge specular rim",
                    valueText = "${(highlightOpacity * 100).roundToInt()}%",
                    value = highlightOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setConvxGlassHighlightOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.AdaptiveContrast,
                    title = "Adaptive Contrast",
                    subtitle = "Automatically keep icons and labels legible over any backdrop",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = adaptiveContrast,
                            onCheckedChange = AppSettings::setConvxGlassAdaptiveContrast,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassAdaptiveContrast(!adaptiveContrast) },
                )
                if (!adaptiveContrast) {
                    RowDivider()
                    SettingsRow(
                        icon = SfIcons.Font,
                        title = "Glass Text Color",
                        subtitle = if (textColorInt == 0) "Theme default" else "Custom label color",
                        enabled = glassActive,
                        trailing = { ColorSwatch(textColor) },
                        onClick = { activeColorPicker = GlassColorTarget.TEXT_COLOR },
                    )
                }
            }

            // Per-Component Glass
            SettingsGroup(header = "Per-Component Glass") {
                SettingsRow(
                    icon = LiquidGlassIcons.MiniPlayerBar,
                    title = "Mini Player",
                    subtitle = "Uses the same Liquid Glass engine & preset as the Nav Bar",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = miniPlayerEnabled,
                            onCheckedChange = AppSettings::setConvxGlassMiniPlayerEnabled,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassMiniPlayerEnabled(!miniPlayerEnabled) },
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.NavDock,
                    title = "Navigation Bar",
                    subtitle = "Uses the same Liquid Glass engine & preset as the Mini Player",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = navBarEnabled,
                            onCheckedChange = AppSettings::setConvxGlassNavBarEnabled,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassNavBarEnabled(!navBarEnabled) },
                )
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.SidePanelRail,
                    title = "Side Panel",
                    subtitle = "Tablet / wide-screen navigation rail glass",
                    enabled = glassActive,
                    trailing = {
                        IosSwitch(
                            checked = sidePanelEnabled,
                            onCheckedChange = AppSettings::setConvxGlassSidePanelEnabled,
                            enabled = glassActive,
                        )
                    },
                    onClick = { AppSettings.setConvxGlassSidePanelEnabled(!sidePanelEnabled) },
                )
            }

            // Side Panel Overrides
            if (sidePanelEnabled) {
                SettingsGroup(header = "Side Panel Overrides") {
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.Vibrancy,
                        title = "Side Panel Vibrancy",
                        valueText = "%.2f".format(sidePanelVibrancy),
                        value = sidePanelVibrancy,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setConvxGlassSidePanelVibrancy,
                    )
                    RowDivider()
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.BlurRadius,
                        title = "Side Panel Blur Radius",
                        valueText = "${sidePanelBlurRadius.roundToInt()} dp",
                        value = sidePanelBlurRadius,
                        valueRange = 0f..100f,
                        enabled = glassActive,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setConvxGlassSidePanelBlurRadius,
                    )
                    RowDivider()
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.LensHeight,
                        title = "Side Panel Lens Height",
                        valueText = "%.2f".format(sidePanelLensHeight),
                        value = sidePanelLensHeight,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setConvxGlassSidePanelLensHeight,
                    )
                    RowDivider()
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.LensRefraction,
                        title = "Side Panel Lens Amount",
                        valueText = "%.2f".format(sidePanelLensAmount),
                        value = sidePanelLensAmount,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setConvxGlassSidePanelLensAmount,
                    )
                    RowDivider()
                    SettingsRow(
                        icon = LiquidGlassIcons.ColorSwatchIcon,
                        title = "Side Panel Tint Color",
                        subtitle = if (sidePanelColorInt == 0) "Adaptive tint" else "Custom tint",
                        enabled = glassActive,
                        trailing = { ColorSwatch(sidePanelTintColor) },
                        onClick = { activeColorPicker = GlassColorTarget.SIDE_PANEL_COLOR },
                    )
                    RowDivider()
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.OpacityChecker,
                        title = "Side Panel Surface Opacity",
                        valueText = "${(sidePanelSurfaceOpacity * 100).roundToInt()}%",
                        value = sidePanelSurfaceOpacity,
                        valueRange = 0f..1f,
                        enabled = glassActive,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setConvxGlassSidePanelSurfaceOpacity,
                    )
                    RowDivider()
                    SettingsRow(
                        icon = SfIcons.Font,
                        title = "Side Panel Text Color",
                        subtitle = if (sidePanelTextColorInt == 0) "Adaptive text" else "Custom text",
                        enabled = glassActive,
                        trailing = { ColorSwatch(sidePanelTextColor) },
                        onClick = { activeColorPicker = GlassColorTarget.SIDE_PANEL_TEXT_COLOR },
                    )
                }
            }

            // Progressive Blur (lightweight basic blur, ON by default, customizable bleed depth)
            SettingsGroup(
                header = "Progressive Blur & Accessibility",
                footer = "Progressive Blur uses lightweight basic blur (not the refraction engine) to keep scrolling fast while softly frosting the top bar edge.",
            ) {
                SettingsRow(
                    icon = LiquidGlassIcons.ProgressiveFade,
                    title = stringResource(R.string.progressive_blur),
                    subtitle = "Lightweight top-edge scroll fade blur (on by default)",
                    enabled = !reduceDynamicBlur,
                    trailing = {
                        IosSwitch(
                            checked = progressiveBlur,
                            onCheckedChange = AppSettings::setProgressiveBlur,
                            enabled = !reduceDynamicBlur,
                        )
                    },
                    onClick = { AppSettings.setProgressiveBlur(!progressiveBlur) },
                )
                if (progressiveBlur && !reduceDynamicBlur) {
                    RowDivider()
                    GlasmioSettingSliderRow(
                        icon = LiquidGlassIcons.BleedDepth,
                        title = "Progressive Blur Bleed",
                        subtitle = "Controls how far down the top blur fades over content",
                        valueText = "${(progressiveBlurDepth * 100f).roundToInt()}%",
                        value = progressiveBlurDepth,
                        valueRange = 0.15f..1.5f,
                        enabled = true,
                        backdrop = sliderBackdrop,
                        onValueChange = AppSettings::setProgressiveBlurDepth,
                    )
                }
                RowDivider()
                SettingsRow(
                    icon = LiquidGlassIcons.TopBarStyleIcon,
                    title = "Top Bar Blur Mode",
                    value = when (topBarBlurStyle) {
                        TopBarBlurStyle.HAZE_PROGRESSIVE -> "Haze Progressive"
                        TopBarBlurStyle.SINGLE_PASS -> "Single Pass"
                    },
                    enabled = !reduceDynamicBlur,
                )
                SegmentedControl(
                    options = listOf("Haze Progressive", "Single Pass"),
                    selectedIndex = topBarBlurStyle.ordinal,
                    onSelect = { idx -> AppSettings.setTopBarBlurStyle(TopBarBlurStyle.entries[idx]) },
                    enabled = !reduceDynamicBlur,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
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
                    icon = SfIcons.Gradient,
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

    activeColorPicker?.let { target ->
        val (title, currentColor, onSelect, onReset) = when (target) {
            GlassColorTarget.SURFACE_TINT -> Quadruple(
                "Surface Tint Color",
                surfaceTintColor,
                AppSettings::setConvxGlassSurfaceTintColor,
                { AppSettings.setConvxGlassSurfaceTintColor(0) },
            )
            GlassColorTarget.PUCK_COLOR -> Quadruple(
                "Selection Puck Color",
                puckColor,
                AppSettings::setConvxGlassPuckColor,
                { AppSettings.setConvxGlassPuckColor(0) },
            )
            GlassColorTarget.HIGHLIGHT_COLOR -> Quadruple(
                "Highlight Rim Color",
                highlightColor,
                AppSettings::setConvxGlassHighlightColor,
                { AppSettings.setConvxGlassHighlightColor(0) },
            )
            GlassColorTarget.TEXT_COLOR -> Quadruple(
                "Glass Text Color",
                textColor,
                AppSettings::setConvxGlassTextColor,
                { AppSettings.setConvxGlassTextColor(0) },
            )
            GlassColorTarget.SIDE_PANEL_COLOR -> Quadruple(
                "Side Panel Tint Color",
                sidePanelTintColor,
                AppSettings::setConvxGlassSidePanelColor,
                { AppSettings.setConvxGlassSidePanelColor(0) },
            )
            GlassColorTarget.SIDE_PANEL_TEXT_COLOR -> Quadruple(
                "Side Panel Text Color",
                sidePanelTextColor,
                AppSettings::setConvxGlassSidePanelTextColor,
                { AppSettings.setConvxGlassSidePanelTextColor(0) },
            )
        }
        IosColorPickerDialog(
            title = title,
            initialColor = currentColor,
            onDismiss = { activeColorPicker = null },
            onConfirm = { argb ->
                onSelect(argb)
                activeColorPicker = null
            },
            onReset = {
                onReset()
                activeColorPicker = null
            },
        )
    }
}

private val LiquidGlassIcons.TopBarStyleIcon: ImageVector
    get() = LiquidGlassIcons.ProgressiveFade

private enum class GlassColorTarget {
    SURFACE_TINT,
    PUCK_COLOR,
    HIGHLIGHT_COLOR,
    TEXT_COLOR,
    SIDE_PANEL_COLOR,
    SIDE_PANEL_TEXT_COLOR,
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun GlasmioSettingSliderRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    backdrop: Backdrop,
    onValueChange: (Float) -> Unit,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ROW_INSET, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.38f),
                modifier = Modifier.size(21.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.45f),
                    )
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        GlasmioSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Scroll-isolated Liquid Glass Refraction Test:
 * - Scroll vertically through Rick Astley (Rickroll!) + iconic album covers & tracks
 * - Consumes all nested scroll & fling deltas so scrolling the test NEVER triggers
 *   the app's real bottom navbar to collapse/expand
 * - Renders BOTH a preview Mini Player and Bottom Nav Bar + Search Circle using the
 *   EXACT same Storm tab icons and Convx 1-layer Liquid Glass preset/settings.
 */
@Composable
private fun RefractionTestPreview(
    config: GlassEffectConfig,
    modifier: Modifier = Modifier,
) {
    val previewBackdrop = rememberLayerBackdrop()
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val listScroll = rememberScrollState()
    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f

    // Swallow all unconsumed scroll & fling so parent GlasmioFoldingNavScrollConnection
    // never sees gestures performed inside this refraction test box.
    val isolateScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = available

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }

    val previewTabs = remember {
        listOf(
            "Home" to StormIcons.Home,
            "Explore" to StormIcons.TabExplore,
            "Radio" to StormIcons.TabRadio,
            "Library" to StormIcons.TabLibrary,
        )
    }

    val previewShape = ContinuousRoundedRectangle(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(previewShape)
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), previewShape)
            .nestedScroll(isolateScroll),
    ) {
        // Scrollable demo track feed with Rick Astley Rickroll & colorful album covers
        Column(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(previewBackdrop)
                .background(if (isDark) Color(0xFF0E0E12) else Color(0xFFF6F7FB))
                .verticalScroll(listScroll)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "SCROLL TO TEST REFRACTION",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Featured album banner card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFD92B6B), Color(0xFF5856D6), Color(0xFF32ADE6)),
                        ),
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = RefractionTestTracks.first().coverUrl,
                    contentDescription = RefractionTestTracks.first().title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(ContinuousRoundedRectangle(10.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = RefractionTestTracks.first().title,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = RefractionTestTracks.first().artist,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Album cover songs list to scroll beneath the floating glass bars
            RefractionTestTracks.forEach { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousRoundedRectangle(12.dp))
                        .background(
                            if (isDark) Color(0xFF1A1A22) else Color.White,
                        )
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(ContinuousRoundedRectangle(8.dp))
                            .background(track.accent.copy(alpha = 0.4f)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isDark) Color.White else Color(0xFF111114),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            color = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF636366),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(track.accent),
                    )
                }
            }
            Spacer(Modifier.height(110.dp))
        }

        // Floating Mini Player + Bottom Nav Bar preview using IDENTICAL Convx glass & Storm icons
        CompositionLocalProvider(LocalConvxAppBackdrop provides previewBackdrop) {
            val sharedGlass = Modifier.convxLiquidGlass(
                config = config,
                shape = pillShape,
                highlightAlpha = 0.3f,
                backdropOverride = previewBackdrop,
            )
            val fgColor = if (config.textColor != Color.Unspecified) {
                config.textColor
            } else if (isDark) {
                Color.White
            } else {
                Color(0xFF111114)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Preview Mini Player pill (same Convx preset!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .then(
                            if (config.miniPlayerEnabled) sharedGlass
                            else Modifier
                                .clip(pillShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)),
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AsyncImage(
                        model = RefractionTestTracks.first().coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(ContinuousRoundedRectangle(6.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = RefractionTestTracks.first().title,
                            color = fgColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Daft Punk",
                            color = fgColor.copy(alpha = 0.68f),
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(17.dp),
                    )
                }

                // Preview Bottom Nav Bar + Search Circle (same Convx preset & exact Storm icons!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (config.navBarEnabled) sharedGlass
                                else Modifier
                                    .clip(pillShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)),
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    ) {
                        previewTabs.forEachIndexed { index, (label, icon) ->
                            val selected = index == 0
                            val itemTint = if (selected) fgColor else fgColor.copy(alpha = 0.72f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                                modifier = Modifier
                                    .clip(pillShape)
                                    .then(
                                        if (selected) {
                                            val puck = if (config.puckColor != Color.Unspecified) {
                                                config.puckColor.copy(alpha = config.puckOpacity * 0.45f)
                                            } else {
                                                Color.White.copy(alpha = config.puckOpacity * 0.22f)
                                            }
                                            Modifier.background(puck)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = itemTint,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = label,
                                    color = itemTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .then(
                                if (config.navBarEnabled) sharedGlass
                                else Modifier
                                    .clip(pillShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = StormIcons.TabSearch,
                            contentDescription = "Search",
                            tint = fgColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}
