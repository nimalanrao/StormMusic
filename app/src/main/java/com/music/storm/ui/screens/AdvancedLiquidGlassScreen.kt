package com.music.storm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.ui.components.IosColorPickerDialog
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.components.isGlassSupported
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.icons.LiquidGlassIcons
import com.music.storm.ui.icons.SfIcons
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
 * Clean, streamlined Glasmio Liquid Glass settings (no heavy live preview, no duplicate controls).
 * Houses engine selection (Legacy vs Glasmio), essential Glasmio optics, Progressive Blur,
 * and Motion & Blur performance options.
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") artworkUrl: String? = null,
) {
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassMode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val progressiveBlurDepth by AppSettings.progressiveBlurDepth.collectAsStateWithLifecycle()
    val progressiveBlurLength by AppSettings.progressiveBlurLength.collectAsStateWithLifecycle()

    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val glassBlurStrength by AppSettings.glassBlurStrength.collectAsStateWithLifecycle()
    val glassRefractionStrength by AppSettings.glassRefractionStrength.collectAsStateWithLifecycle()
    val glassAdaptiveColor by AppSettings.glassAdaptiveColor.collectAsStateWithLifecycle()
    val surfaceTintInt by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val glassSupported = isGlassSupported()
    val glasmioActive = liquidGlass && glassSupported && !reduceDynamicBlur && liquidGlassMode == LiquidGlassMode.ADVANCED
    val haptics = rememberHaptics()

    val defaultTint = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF6F6F7)
    val surfaceTintColor = if (surfaceTintInt == 0) defaultTint else Color(surfaceTintInt)
    var showTintPicker by remember { mutableStateOf(false) }

    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceBg) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
            ),
    ) {
        SettingsPageTitle("Liquid Glass")

        SettingsGroup(
            header = "Engine",
            footer = "Legacy uses BitChord's lightweight glass. Advanced uses Glasmio's native iOS Liquid Glass.",
            topSpacing = 8.dp,
        ) {
            SettingsRow(
                icon = LiquidGlassIcons.PresetPanes,
                title = "Glass Engine",
                subtitle = if (liquidGlassMode == LiquidGlassMode.LEGACY) {
                    "Legacy Liquid Glass (BitChord)"
                } else {
                    "Glasmio Liquid Glass"
                },
                value = if (liquidGlassMode == LiquidGlassMode.LEGACY) "Legacy" else "Glasmio",
                enabled = liquidGlass && glassSupported,
            )
            SegmentedControl(
                options = listOf("Legacy", "Glasmio"),
                selectedIndex = if (liquidGlassMode == LiquidGlassMode.LEGACY) 0 else 1,
                onSelect = { idx ->
                    haptics.play(Haptic.Tap)
                    AppSettings.setLiquidGlassMode(
                        if (idx == 0) LiquidGlassMode.LEGACY else LiquidGlassMode.ADVANCED,
                    )
                },
                enabled = liquidGlass && glassSupported,
                modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
            )
        }

        SettingsGroup(
            header = "Glasmio Glass",
            footer = "Essential tuning for Glasmio Liquid Glass without extra overhead.",
        ) {
            GlasmioSettingSliderRow(
                icon = LiquidGlassIcons.LiquidDrop,
                title = "Glass Style",
                subtitle = "Clear to Tinted optical diffusion",
                valueText = glassDiffusionLabel(glassDiffusion),
                value = glassDiffusion,
                valueRange = 0f..1f,
                enabled = glasmioActive,
                backdrop = sliderBackdrop,
                onValueChange = AppSettings::setGlassDiffusion,
            )
            RowDivider()
            GlasmioSettingSliderRow(
                icon = LiquidGlassIcons.OpacityChecker,
                title = "Tint Strength",
                subtitle = "Surface wash opacity",
                valueText = "${(glassTintStrength * 100f).roundToInt()}%",
                value = glassTintStrength,
                valueRange = AppSettings.MIN_GLASS_TINT_STRENGTH..AppSettings.MAX_GLASS_TINT_STRENGTH,
                enabled = glasmioActive,
                backdrop = sliderBackdrop,
                onValueChange = AppSettings::setGlassTintStrength,
            )
            RowDivider()
            GlasmioSettingSliderRow(
                icon = LiquidGlassIcons.BlurRadius,
                title = "Blur Strength",
                subtitle = "Backdrop frost intensity",
                valueText = "${(glassBlurStrength * 100f).roundToInt()}%",
                value = glassBlurStrength,
                valueRange = AppSettings.MIN_GLASS_BLUR_STRENGTH..AppSettings.MAX_GLASS_BLUR_STRENGTH,
                enabled = glasmioActive,
                backdrop = sliderBackdrop,
                onValueChange = AppSettings::setGlassBlurStrength,
            )
            RowDivider()
            GlasmioSettingSliderRow(
                icon = LiquidGlassIcons.LensRefraction,
                title = "Refraction",
                subtitle = "Edge lens distortion amount",
                valueText = "${(glassRefractionStrength * 100f).roundToInt()}%",
                value = glassRefractionStrength,
                valueRange = AppSettings.MIN_GLASS_REFRACTION_STRENGTH..AppSettings.MAX_GLASS_REFRACTION_STRENGTH,
                enabled = glasmioActive,
                backdrop = sliderBackdrop,
                onValueChange = AppSettings::setGlassRefractionStrength,
            )
            RowDivider()
            SettingsRow(
                icon = LiquidGlassIcons.ColorSwatchIcon,
                title = "Surface Tint Color",
                subtitle = if (surfaceTintInt == 0) "Adaptive theme tint" else "Custom tint",
                enabled = glasmioActive,
                trailing = { ColorSwatch(surfaceTintColor) },
                onClick = { showTintPicker = true },
            )
            RowDivider()
            SettingsRow(
                icon = LiquidGlassIcons.AdaptiveContrast,
                title = "Adaptive Color",
                subtitle = "Shift glass polarity from backdrop brightness",
                enabled = glasmioActive,
                trailing = {
                    IosSwitch(
                        checked = glassAdaptiveColor,
                        onCheckedChange = AppSettings::setGlassAdaptiveColor,
                        enabled = glasmioActive,
                    )
                },
                onClick = { AppSettings.setGlassAdaptiveColor(!glassAdaptiveColor) },
            )
        }

        SettingsGroup(header = "Top Bar & Blur") {
            SettingsRow(
                icon = LiquidGlassIcons.ProgressiveFade,
                title = stringResource(R.string.progressive_blur),
                subtitle = "Soft top-edge progressive blur over scrolling content",
                enabled = liquidGlass && !reduceDynamicBlur,
                trailing = {
                    IosSwitch(
                        checked = progressiveBlur,
                        onCheckedChange = AppSettings::setProgressiveBlur,
                        enabled = liquidGlass && !reduceDynamicBlur,
                    )
                },
                onClick = { AppSettings.setProgressiveBlur(!progressiveBlur) },
            )
            if (progressiveBlur && liquidGlass && !reduceDynamicBlur) {
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.BlurRadius,
                    title = "Progressive Blur Depth",
                    subtitle = "Top edge blur intensity",
                    valueText = "${(progressiveBlurDepth * 100f).roundToInt()}%",
                    value = progressiveBlurDepth,
                    valueRange = 0.15f..1.5f,
                    enabled = true,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setProgressiveBlurDepth,
                )
                RowDivider()
                GlasmioSettingSliderRow(
                    icon = LiquidGlassIcons.ProgressiveFade,
                    title = "Progressive Blur Length",
                    subtitle = "How far down the progressive blur extends",
                    valueText = "${(progressiveBlurLength * 100f).roundToInt()}%",
                    value = progressiveBlurLength,
                    valueRange = 0.5f..3.0f,
                    enabled = true,
                    backdrop = sliderBackdrop,
                    onValueChange = AppSettings::setProgressiveBlurLength,
                )
            }
        }

        SettingsGroup(
            header = "Motion & Effects",
            footer = "Reduce GPU blur, motion, or additive blending for lower-end devices.",
        ) {
            SettingsRow(
                icon = SfIcons.MotionPhotosOff,
                title = stringResource(R.string.reduce_animation),
                subtitle = stringResource(R.string.reduce_animation_subtitle),
                trailing = {
                    IosSwitch(
                        checked = reduceAnimation,
                        onCheckedChange = AppSettings::setReduceAnimation,
                    )
                },
                onClick = { AppSettings.setReduceAnimation(!reduceAnimation) },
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

    if (showTintPicker) {
        IosColorPickerDialog(
            title = "Surface Tint Color",
            initialColor = surfaceTintColor,
            onDismiss = { showTintPicker = false },
            onConfirm = { argb ->
                AppSettings.setConvxGlassSurfaceTintColor(argb)
                showTintPicker = false
            },
            onReset = {
                AppSettings.setConvxGlassSurfaceTintColor(0)
                showTintPicker = false
            },
        )
    }
}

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
