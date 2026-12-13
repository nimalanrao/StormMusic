package com.music.storm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.ConvxGlassStyle
import com.music.storm.data.settings.TopBarBlurStyle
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
import com.music.storm.ui.icons.SfIcons
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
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

private val GlassColorPresets: List<Pair<String, Color>> = listOf(
    "White" to Color(0xFFFFFFFF),
    "Light Frosted" to Color(0xFFFBFBFB),
    "Silver" to Color(0xFFD1D1D1),
    "Slate" to Color(0xFF4A4A4E),
    "Charcoal" to Color(0xFF2E2E2E),
    "Obsidian" to Color(0xFF171717),
    "Pitch Black" to Color(0xFF000000),
    "Apple Red" to Color(0xFFFA2D48),
    "Coral" to Color(0xFFFF5E57),
    "Amber" to Color(0xFFFFB300),
    "Emerald" to Color(0xFF34C759),
    "Sky" to Color(0xFF32ADE6),
    "Cobalt" to Color(0xFF0A84FF),
    "Indigo" to Color(0xFF5856D6),
    "Magenta" to Color(0xFFFF2D55),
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
 * 1:1 Convx Liquid Glass customization page inside Settings -> Appearance.
 * Includes the live pannable Convx 1-layer glass preview and every Convx glass
 * parameter: Effects, Appearance, Per-Component toggles, Side Panel overrides,
 * and Top Bar Blur Style.
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
) {
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()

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
        puckColorInt, puckOpacity, adaptiveContrast, textColor,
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
        )
    }

    var activeColorPicker by remember { mutableStateOf<GlassColorTarget?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        // Pinned 1:1 Convx interactive pannable live glass preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = GROUP_INSET, vertical = 10.dp),
        ) {
            ConvxGlassLivePreview(
                config = previewConfig,
                artworkUrl = artworkUrl,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Blur Strength",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${blurRadius.roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = blurRadius.coerceIn(0f, 100f),
                onValueChange = AppSettings::setConvxGlassBlurRadius,
                valueRange = 0f..100f,
                enabled = glassActive,
                modifier = Modifier.fillMaxWidth(),
            )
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
            // Global enable + Style
            SettingsGroup(
                header = "Liquid Glass Engine",
                footer = "Powered by Convx's single-layer pooled AGSL engine. All glass surfaces share one 0.35× backdrop pass for smooth scrolling.",
                topSpacing = 14.dp,
            ) {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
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
                    icon = SfIcons.Tune,
                    title = "Glass Style",
                    value = when (glassStyle) {
                        ConvxGlassStyle.LIQUID -> "Liquid"
                        ConvxGlassStyle.BLUR -> "Blur"
                        ConvxGlassStyle.TRANSPARENT -> "Transparent"
                    },
                    enabled = glassActive,
                )
                SegmentedControl(
                    options = listOf("Liquid", "Blur", "Transparent"),
                    selectedIndex = glassStyle.ordinal,
                    onSelect = { idx ->
                        AppSettings.setConvxGlassStyle(ConvxGlassStyle.entries[idx])
                    },
                    enabled = glassActive,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
            }

            // 1:1 Convx Effects section
            SettingsGroup(
                header = "Effects",
                footer = "Adjust saturation vibrancy, frost blur radius, menu backdrop resolution, and optical lens geometry.",
            ) {
                GlassSliderRow(
                    title = "Vibrancy",
                    subtitle = "Color saturation boost through glass",
                    valueText = "%.2f".format(vibrancy),
                    value = vibrancy,
                    valueRange = 0f..2f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxGlassVibrancy,
                )
                RowDivider()
                GlassSliderRow(
                    title = "Blur Radius",
                    subtitle = "Backdrop Gaussian frost radius",
                    valueText = "${blurRadius.roundToInt()} dp",
                    value = blurRadius,
                    valueRange = 0f..100f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxGlassBlurRadius,
                )
                RowDivider()
                GlassSliderRow(
                    title = "Menu Backdrop Resolution",
                    subtitle = "Capture scale for floating glass menus",
                    valueText = "${(menuResolution * 100).roundToInt()}%",
                    value = menuResolution,
                    valueRange = 0.3f..1.0f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxMenuBackdropResolution,
                )
                RowDivider()
                GlassSliderRow(
                    title = "Lens Height",
                    subtitle = "Thickness of the refractive liquid rim",
                    valueText = "%.2f".format(lensHeight),
                    value = lensHeight,
                    valueRange = 0f..2f,
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    onValueChange = AppSettings::setConvxGlassLensHeight,
                )
                RowDivider()
                GlassSliderRow(
                    title = "Lens Amount",
                    subtitle = "Optical refraction strength along edges",
                    valueText = "%.2f".format(lensAmount),
                    value = lensAmount,
                    valueRange = 0f..2f,
                    enabled = glassActive && glassStyle == ConvxGlassStyle.LIQUID,
                    onValueChange = AppSettings::setConvxGlassLensAmount,
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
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
                    icon = SfIcons.Tune,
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

            // 1:1 Convx Appearance section
            SettingsGroup(header = "Appearance") {
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = "Surface Tint Color",
                    subtitle = if (surfaceTintInt == 0) "Adaptive theme tint" else "Custom tint",
                    enabled = glassActive,
                    trailing = { ColorSwatch(surfaceTintColor) },
                    onClick = { activeColorPicker = GlassColorTarget.SURFACE_TINT },
                )
                RowDivider()
                GlassSliderRow(
                    title = "Surface Opacity",
                    subtitle = "Opacity of the tinted glass fill",
                    valueText = "${(surfaceOpacity * 100).roundToInt()}%",
                    value = surfaceOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxGlassSurfaceOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = "Selection Puck Color",
                    subtitle = if (puckColorInt == 0) "Adaptive puck wash" else "Custom puck color",
                    enabled = glassActive,
                    trailing = { ColorSwatch(puckColor) },
                    onClick = { activeColorPicker = GlassColorTarget.PUCK_COLOR },
                )
                RowDivider()
                GlassSliderRow(
                    title = "Selection Puck Opacity",
                    subtitle = "Wash opacity for active pill selection",
                    valueText = "${(puckOpacity * 100).roundToInt()}%",
                    value = puckOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxGlassPuckOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = "Highlight Rim Color",
                    subtitle = if (highlightColorInt == 0) "Adaptive specular rim" else "Custom rim color",
                    enabled = glassActive,
                    trailing = { ColorSwatch(highlightColor) },
                    onClick = { activeColorPicker = GlassColorTarget.HIGHLIGHT_COLOR },
                )
                RowDivider()
                GlassSliderRow(
                    title = "Highlight Rim Opacity",
                    subtitle = "Intensity of the edge specular rim",
                    valueText = "${(highlightOpacity * 100).roundToInt()}%",
                    value = highlightOpacity,
                    valueRange = 0f..1f,
                    enabled = glassActive,
                    onValueChange = AppSettings::setConvxGlassHighlightOpacity,
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Brightness,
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
                        icon = SfIcons.Appearance,
                        title = "Glass Text Color",
                        subtitle = if (textColorInt == 0) "Theme default" else "Custom label color",
                        enabled = glassActive,
                        trailing = { ColorSwatch(textColor) },
                        onClick = { activeColorPicker = GlassColorTarget.TEXT_COLOR },
                    )
                }
            }

            // 1:1 Convx Per-Component Toggles
            SettingsGroup(header = "Per-Component Glass") {
                SettingsRow(
                    icon = SfIcons.MusicNote,
                    title = "Mini Player",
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
                    icon = SfIcons.Appearance,
                    title = "Navigation Bar",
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
                    icon = SfIcons.Appearance,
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

            // 1:1 Convx Side Panel Overrides
            if (sidePanelEnabled) {
                SettingsGroup(header = "Side Panel Overrides") {
                    GlassSliderRow(
                        title = "Side Panel Vibrancy",
                        valueText = "%.2f".format(sidePanelVibrancy),
                        value = sidePanelVibrancy,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        onValueChange = AppSettings::setConvxGlassSidePanelVibrancy,
                    )
                    RowDivider()
                    GlassSliderRow(
                        title = "Side Panel Blur Radius",
                        valueText = "${sidePanelBlurRadius.roundToInt()} dp",
                        value = sidePanelBlurRadius,
                        valueRange = 0f..100f,
                        enabled = glassActive,
                        onValueChange = AppSettings::setConvxGlassSidePanelBlurRadius,
                    )
                    RowDivider()
                    GlassSliderRow(
                        title = "Side Panel Lens Height",
                        valueText = "%.2f".format(sidePanelLensHeight),
                        value = sidePanelLensHeight,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        onValueChange = AppSettings::setConvxGlassSidePanelLensHeight,
                    )
                    RowDivider()
                    GlassSliderRow(
                        title = "Side Panel Lens Amount",
                        valueText = "%.2f".format(sidePanelLensAmount),
                        value = sidePanelLensAmount,
                        valueRange = 0f..2f,
                        enabled = glassActive,
                        onValueChange = AppSettings::setConvxGlassSidePanelLensAmount,
                    )
                    RowDivider()
                    SettingsRow(
                        icon = SfIcons.Gradient,
                        title = "Side Panel Tint Color",
                        subtitle = if (sidePanelColorInt == 0) "Adaptive tint" else "Custom tint",
                        enabled = glassActive,
                        trailing = { ColorSwatch(sidePanelTintColor) },
                        onClick = { activeColorPicker = GlassColorTarget.SIDE_PANEL_COLOR },
                    )
                    RowDivider()
                    GlassSliderRow(
                        title = "Side Panel Surface Opacity",
                        valueText = "${(sidePanelSurfaceOpacity * 100).roundToInt()}%",
                        value = sidePanelSurfaceOpacity,
                        valueRange = 0f..1f,
                        enabled = glassActive,
                        onValueChange = AppSettings::setConvxGlassSidePanelSurfaceOpacity,
                    )
                    RowDivider()
                    SettingsRow(
                        icon = SfIcons.Appearance,
                        title = "Side Panel Text Color",
                        subtitle = if (sidePanelTextColorInt == 0) "Adaptive text" else "Custom text",
                        enabled = glassActive,
                        trailing = { ColorSwatch(sidePanelTextColor) },
                        onClick = { activeColorPicker = GlassColorTarget.SIDE_PANEL_TEXT_COLOR },
                    )
                }
            }

            // Top bar blur + accessibility
            SettingsGroup(header = "Top Bar & Accessibility") {
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = "Top Bar Blur Style",
                    value = when (topBarBlurStyle) {
                        TopBarBlurStyle.HAZE_PROGRESSIVE -> "Haze Progressive"
                        TopBarBlurStyle.SINGLE_PASS -> "Single Pass"
                    },
                    enabled = glassActive,
                )
                SegmentedControl(
                    options = listOf("Haze Progressive", "Single Pass"),
                    selectedIndex = topBarBlurStyle.ordinal,
                    onSelect = { idx ->
                        AppSettings.setTopBarBlurStyle(TopBarBlurStyle.entries[idx])
                    },
                    enabled = glassActive,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = stringResource(R.string.progressive_blur),
                    subtitle = "Softly blurs content scrolling beneath the status bar",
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
        GlassColorPickerDialog(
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
private fun GlassSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ROW_INSET, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 1:1 port of Convx's interactive pannable [GlassLivePreview].
 * Drag horizontally across the artwork/gradient to watch the 1-layer glass refraction track live.
 */
@Composable
private fun ConvxGlassLivePreview(
    config: GlassEffectConfig,
    artworkUrl: String?,
    modifier: Modifier = Modifier,
) {
    val previewBackdrop = rememberLayerBackdrop()
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val imageScroll = rememberScrollState()

    val previewTabs = remember {
        listOf(
            "Home" to Icons.Rounded.Home,
            "Explore" to Icons.Rounded.Explore,
            "Radio" to Icons.Rounded.Radio,
            "Library" to Icons.Rounded.LibraryMusic,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFF2D55),
                            Color(0xFF5856D6),
                            Color(0xFF32ADE6),
                            Color(0xFF34C759),
                        ),
                    ),
                ),
        ) {
            val panelWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(imageScroll),
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(panelWidth * 1.8f),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(panelWidth * 1.8f)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF0E1428),
                                        Color(0xFFFF2D55),
                                        Color(0xFF5856D6),
                                        Color(0xFF32ADE6),
                                        Color(0xFF34C759),
                                        Color(0xFFFFB300),
                                    ),
                                ),
                            ),
                    )
                }
            }
        }

        Text(
            text = "DRAG TO TEST REFRACTION",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )

        CompositionLocalProvider(LocalConvxAppBackdrop provides previewBackdrop) {
            val previewGlass = Modifier.convxLiquidGlass(
                config = config,
                shape = pillShape,
                highlightAlpha = 0.3f,
                backdropOverride = previewBackdrop,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .fillMaxWidth(0.88f)
                    .height(IntrinsicSize.Max),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = previewGlass
                        .weight(1f)
                        .padding(4.dp),
                ) {
                    previewTabs.forEachIndexed { index, (label, icon) ->
                        val selected = index == 0
                        val itemTint = if (selected) {
                            Color(0xFFFA2D48)
                        } else if (config.textColor != Color.Unspecified) {
                            config.textColor
                        } else {
                            Color.White
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                            modifier = Modifier
                                .clip(pillShape)
                                .then(
                                    if (selected && config.puckColor != Color.Unspecified) {
                                        Modifier.background(config.puckColor.copy(alpha = config.puckOpacity))
                                    } else if (selected) {
                                        Modifier.background(Color.White.copy(alpha = config.puckOpacity * 0.25f))
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = itemTint,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = label,
                                color = itemTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 9.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .then(previewGlass),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (config.textColor != Color.Unspecified) config.textColor else Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onReset: () -> Unit,
) {
    var r by remember(initialColor) { mutableFloatStateOf(initialColor.red) }
    var g by remember(initialColor) { mutableFloatStateOf(initialColor.green) }
    var b by remember(initialColor) { mutableFloatStateOf(initialColor.blue) }
    val picked = Color(red = r, green = g, blue = b, alpha = 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(picked)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                )
                // Preset swatches
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassColorPresets.chunked(5).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            row.forEach { (_, preset) ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(preset)
                                        .border(
                                            width = if (preset.toArgb() == picked.toArgb()) 2.dp else 1.dp,
                                            color = if (preset.toArgb() == picked.toArgb()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            r = preset.red
                                            g = preset.green
                                            b = preset.blue
                                        },
                                )
                            }
                        }
                    }
                }
                Text("Red ${(r * 255).roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = r, onValueChange = { r = it }, valueRange = 0f..1f)
                Text("Green ${(g * 255).roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = g, onValueChange = { g = it }, valueRange = 0f..1f)
                Text("Blue ${(b * 255).roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = b, onValueChange = { b = it }, valueRange = 0f..1f)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text("Adaptive") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked.toArgb()) }) { Text("Apply") }
        },
    )
}
