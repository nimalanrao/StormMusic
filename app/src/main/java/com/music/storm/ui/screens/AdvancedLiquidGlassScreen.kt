package com.music.storm.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.ui.components.GlassStyle
import com.music.storm.ui.components.IosColorPickerDialog
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.components.LargePageTitle
import com.music.storm.ui.components.LiquidSlider
import com.music.storm.ui.components.isGlassSupported
import com.music.storm.ui.components.rememberPageTitle
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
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

private fun pct(v: Float): String = "${(v * 100f).roundToInt()}%"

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
 * Unified Liquid Glass Studio for Storm's 4 mutually exclusive visual modes:
 * - **Low End** (solid surfaces, zero dynamic blur, lowest RAM/GPU load)
 * - **Legacy** (classic Kyant0 backdrop glass + Frost/Ultra Smooth presets)
 * - **Glasmio** (native iOS Liquid Glass + optical diffusion, refraction, tint)
 * - **Auren** (1:1 Auden Liquid Glass — size-adaptive IPR refraction, Prism spectral option, touch flex)
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") artworkUrl: String? = null,
) {
    val mode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val glassUltraSmooth by AppSettings.glassUltraSmooth.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()

    // Glasmio tuning
    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val glassBlurStrength by AppSettings.glassBlurStrength.collectAsStateWithLifecycle()
    val glassRefractionStrength by AppSettings.glassRefractionStrength.collectAsStateWithLifecycle()
    val glassChromaticAberration by AppSettings.glassChromaticAberration.collectAsStateWithLifecycle()
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val customSurfaceTintInt by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()

    // Auren tuning
    val aurenOpacity by AppSettings.glassOpacity.collectAsStateWithLifecycle()
    val aurenBlur by AppSettings.aurenGlassBlur.collectAsStateWithLifecycle()
    val aurenStyle by AppSettings.aurenGlassStyle.collectAsStateWithLifecycle()
    val aurenAccentTint by AppSettings.aurenGlassAccentTint.collectAsStateWithLifecycle()

    val supported = isGlassSupported()
    val isLowEnd = mode == LiquidGlassMode.LOW_END
    val haptics = rememberHaptics()
    var showTintPicker by remember { mutableStateOf(false) }

    val pageTitle = rememberPageTitle("Liquid Glass")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        LargePageTitle(pageTitle)

        SettingsGroup(header = "VISUAL MODE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassModeTile(
                        title = "Low End",
                        subtitle = "No blur · Max FPS",
                        icon = Icons.Rounded.BatterySaver,
                        selected = mode == LiquidGlassMode.LOW_END,
                        enabled = true,
                        onClick = {
                            haptics.play(Haptic.Select)
                            AppSettings.setLiquidGlassMode(LiquidGlassMode.LOW_END)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassModeTile(
                        title = "Legacy",
                        subtitle = "Classic backdrop",
                        icon = Icons.Rounded.Layers,
                        selected = mode == LiquidGlassMode.LEGACY,
                        enabled = supported,
                        onClick = {
                            haptics.play(Haptic.Select)
                            AppSettings.setLiquidGlassMode(LiquidGlassMode.LEGACY)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassModeTile(
                        title = "Glasmio",
                        subtitle = "iOS native glass",
                        icon = Icons.Rounded.BlurOn,
                        selected = mode == LiquidGlassMode.GLASMIO,
                        enabled = supported,
                        onClick = {
                            haptics.play(Haptic.Select)
                            AppSettings.setLiquidGlassMode(LiquidGlassMode.GLASMIO)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassModeTile(
                        title = "Auren",
                        subtitle = "IPR & Prism glass",
                        icon = Icons.Rounded.Diamond,
                        selected = mode == LiquidGlassMode.AUREN,
                        enabled = supported,
                        onClick = {
                            haptics.play(Haptic.Select)
                            AppSettings.setLiquidGlassMode(LiquidGlassMode.AUREN)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!supported) {
                    Text(
                        text = "Liquid Glass modes require Android 12 or higher. Using Low End mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "glassModeControls",
        ) { activeMode ->
            Column(Modifier.fillMaxWidth()) {
                when (activeMode) {
                    LiquidGlassMode.LOW_END -> {
                        SettingsGroup(header = "LOW END MODE") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Liquid Glass and dynamic blur are completely disabled.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "All bars, menus, and sheets render with solid crisp surfaces so older GPUs stay smooth and battery-friendly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    LiquidGlassMode.LEGACY -> {
                        SettingsGroup(header = "LEGACY OPTIONS") {
                            GlassSwitchRow(
                                title = "Frost Performance Mode",
                                subtitle = "Skip edge lens shader and use lighter frost blur",
                                checked = glassPerformance,
                                onCheckedChange = AppSettings::setGlassPerformance,
                            )
                            RowDivider()
                            GlassSwitchRow(
                                title = "Ultra Smooth Mode",
                                subtitle = "Lowest backdrop resolution for maximum frame pacing",
                                checked = glassUltraSmooth,
                                onCheckedChange = AppSettings::setGlassUltraSmooth,
                            )
                        }
                    }

                    LiquidGlassMode.GLASMIO -> {
                        SettingsGroup(header = "GLASMIO OPTICS") {
                            GlassSliderRow(
                                title = "Diffusion",
                                valueLabel = glassDiffusionLabel(glassDiffusion),
                                value = glassDiffusion,
                                valueRange = 0f..1f,
                                onValueChange = AppSettings::setGlassDiffusion,
                            )
                            RowDivider()
                            GlassSliderRow(
                                title = "Blur Strength",
                                valueLabel = pct(glassBlurStrength),
                                value = glassBlurStrength,
                                valueRange = 0.25f..1.8f,
                                onValueChange = AppSettings::setGlassBlurStrength,
                            )
                            RowDivider()
                            GlassSliderRow(
                                title = "Refraction",
                                valueLabel = pct(glassRefractionStrength),
                                value = glassRefractionStrength,
                                valueRange = 0f..1.8f,
                                onValueChange = AppSettings::setGlassRefractionStrength,
                            )
                            RowDivider()
                            GlassSliderRow(
                                title = "Chromatic Aberration",
                                valueLabel = pct(glassChromaticAberration),
                                value = glassChromaticAberration,
                                valueRange = 0f..2f,
                                onValueChange = AppSettings::setGlassChromaticAberration,
                            )
                            RowDivider()
                            GlassSliderRow(
                                title = "Tint Strength",
                                valueLabel = pct(glassTintStrength),
                                value = glassTintStrength,
                                valueRange = AppSettings.MIN_GLASS_TINT_STRENGTH..AppSettings.MAX_GLASS_TINT_STRENGTH,
                                onValueChange = AppSettings::setGlassTintStrength,
                            )
                            RowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showTintPicker = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Surface Tint Color",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (customSurfaceTintInt == 0) "Automatic" else "Custom tint active",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                ColorSwatch(
                                    color = if (customSurfaceTintInt == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color(customSurfaceTintInt)
                                    },
                                )
                            }
                        }
                    }

                    LiquidGlassMode.AUREN -> {
                        SettingsGroup(header = "AUREN LIQUID GLASS") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Glass Style",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                SegmentedControl(
                                    options = listOf("Dynamic (IPR)", "Prism (Spectral)"),
                                    selectedIndex = if (aurenStyle == GlassStyle.PRISM) 1 else 0,
                                    onSelect = { idx ->
                                        haptics.play(Haptic.Select)
                                        AppSettings.setAurenGlassStyle(
                                            if (idx == 1) GlassStyle.PRISM else GlassStyle.LIQUID,
                                        )
                                    },
                                )
                            }
                            RowDivider()
                            GlassSliderRow(
                                title = "Glass Density",
                                valueLabel = pct(aurenOpacity / 1.5f),
                                value = aurenOpacity,
                                valueRange = 0.15f..1.5f,
                                onValueChange = AppSettings::setGlassOpacity,
                            )
                            RowDivider()
                            GlassSliderRow(
                                title = "Blur Intensity",
                                valueLabel = pct(aurenBlur),
                                value = aurenBlur,
                                valueRange = 0.25f..2.0f,
                                onValueChange = AppSettings::setAurenGlassBlur,
                            )
                            RowDivider()
                            GlassSwitchRow(
                                title = "Tint With Accent Color",
                                subtitle = "Wash Auren glass panels with Storm's theme accent",
                                checked = aurenAccentTint,
                                onCheckedChange = AppSettings::setAurenGlassAccentTint,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsGroup(header = "TOP EDGE & MOTION") {
            GlassSwitchRow(
                title = "Progressive Blur",
                subtitle = "Ultra-optimized native top-edge blur while scrolling",
                checked = progressiveBlur && !isLowEnd,
                enabled = supported && !isLowEnd,
                onCheckedChange = AppSettings::setProgressiveBlur,
            )
            RowDivider()
            GlassSwitchRow(
                title = "Reduce Animation",
                subtitle = "Disable spring motion, depth scale, and page parallax",
                checked = reduceAnimation,
                onCheckedChange = AppSettings::setReduceAnimation,
            )
            RowDivider()
            GlassSwitchRow(
                title = "Disable Blend Effects",
                subtitle = "Draw player glyphs in solid white instead of artwork blend",
                checked = disableBlendEffects,
                onCheckedChange = AppSettings::setDisableBlendEffects,
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingsGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.play(Haptic.Select)
                        AppSettings.resetAdvancedLiquidGlass()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Reset Liquid Glass Defaults",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(Modifier.height(32.dp))
    }

    if (showTintPicker) {
        IosColorPickerDialog(
            title = "Surface Tint Color",
            initialColor = if (customSurfaceTintInt == 0) MaterialTheme.colorScheme.surface else Color(customSurfaceTintInt),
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
private fun GlassModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val bg = if (selected) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val borderColor = if (selected) primary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 0.75.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GlassSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.45f),
            )
        }
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun GlassSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)
        LiquidSlider(
            value = normalized,
            onValueChange = { t -> onValueChange(valueRange.start + t.coerceIn(0f, 1f) * span) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
