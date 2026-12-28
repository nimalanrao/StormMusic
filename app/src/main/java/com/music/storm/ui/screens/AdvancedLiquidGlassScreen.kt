package com.music.storm.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.GlassBarLayout
import com.music.storm.data.settings.GlassClarity
import com.music.storm.data.settings.GlassCustom
import com.music.storm.data.settings.GlassImportResult
import com.music.storm.data.settings.GlassPreset
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.data.settings.ZenithGlassSettings
import com.music.storm.ui.components.IosColorPickerDialog
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.components.PillTextField
import com.music.storm.ui.components.isGlassSupported
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import com.music.storm.ui.icons.LiquidGlassIcons
import com.music.storm.ui.icons.SfIcons
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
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

private fun pct(v: Float): String = "${(v * 100f).roundToInt()}%"
private fun dpText(v: Float): String = if (v % 1f == 0f) "${v.toInt()} dp" else "${"%.1f".format(v)} dp"
private fun spText(v: Float): String = if (v % 1f == 0f) "${v.toInt()} sp" else "${"%.1f".format(v)} sp"
private fun snapHalf(v: Float): Float = (v * 2f).roundToInt() / 2f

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
 * Unified Liquid Glass Studio for Storm's 3 glass engines:
 * - **Legacy** (BitChord lightweight glass)
 * - **Glasmio** (native iOS Liquid Glass, adaptive removed)
 * - **Zenith** (iOS 27 AGSL rim glass with all 1:1 settings organized into 4 easy tabs)
 */
@Composable
fun AdvancedLiquidGlassScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") artworkUrl: String? = null,
) {
    val context = LocalContext.current
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassMode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val glassUltraSmooth by AppSettings.glassUltraSmooth.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val progressiveBlurDepth by AppSettings.progressiveBlurDepth.collectAsStateWithLifecycle()
    val progressiveBlurLength by AppSettings.progressiveBlurLength.collectAsStateWithLifecycle()

    // Glasmio settings (no adaptive)
    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val glassBlurStrength by AppSettings.glassBlurStrength.collectAsStateWithLifecycle()
    val glassRefractionStrength by AppSettings.glassRefractionStrength.collectAsStateWithLifecycle()
    val surfaceTintInt by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()

    // Zenith 1:1 settings
    val zenithClarity by ZenithGlassSettings.glassClarity.collectAsStateWithLifecycle()
    val zenithFrosted by ZenithGlassSettings.frostedGlass.collectAsStateWithLifecycle()
    val zenithCustom by ZenithGlassSettings.glassCustom.collectAsStateWithLifecycle()
    val zenithIndicator by ZenithGlassSettings.glassIndicator.collectAsStateWithLifecycle()
    val zenithBar by ZenithGlassSettings.glassBar.collectAsStateWithLifecycle()
    val zenithUserPresets by ZenithGlassSettings.glassUserPresets.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val glassSupported = isGlassSupported()
    val engineEnabled = liquidGlass && glassSupported && !reduceDynamicBlur
    val haptics = rememberHaptics()

    val defaultTint = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF6F6F7)
    val surfaceTintColor = if (surfaceTintInt == 0) defaultTint else Color(surfaceTintInt)
    var showTintPicker by remember { mutableStateOf(false) }
    var zenithTab by remember { mutableIntStateOf(0) } // 0=Presets, 1=Surface, 2=Indicator, 3=Nav Bar
    var showSavePresetSheet by remember { mutableStateOf(false) }
    var showImportPresetSheet by remember { mutableStateOf(false) }

    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceBg) }
    val api33 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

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

        // Engine Picker (Legacy / Glasmio / Zenith) with individual icons
        SettingsGroup(
            header = "Glass Engine",
            footer = when (liquidGlassMode) {
                LiquidGlassMode.LEGACY -> "Legacy uses BitChord's lightweight refracting glass."
                LiquidGlassMode.ADVANCED -> "Glasmio uses native iOS Liquid Glass optics."
                LiquidGlassMode.ZENITH -> "Zenith uses iOS 27 AGSL rim glass with full optical, indicator & bar tuning."
            },
            topSpacing = 8.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EngineChoiceTile(
                    icon = SfIcons.BlurOn,
                    label = "Legacy",
                    selected = liquidGlassMode == LiquidGlassMode.LEGACY,
                    enabled = liquidGlass && glassSupported,
                    onClick = {
                        haptics.play(Haptic.Select)
                        AppSettings.setLiquidGlassMode(LiquidGlassMode.LEGACY)
                    },
                    modifier = Modifier.weight(1f),
                )
                EngineChoiceTile(
                    icon = LiquidGlassIcons.PresetPanes,
                    label = "Glasmio",
                    selected = liquidGlassMode == LiquidGlassMode.ADVANCED,
                    enabled = liquidGlass && glassSupported,
                    onClick = {
                        haptics.play(Haptic.Select)
                        AppSettings.setLiquidGlassMode(LiquidGlassMode.ADVANCED)
                    },
                    modifier = Modifier.weight(1f),
                )
                EngineChoiceTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Zenith",
                    selected = liquidGlassMode == LiquidGlassMode.ZENITH,
                    enabled = liquidGlass && glassSupported,
                    onClick = {
                        haptics.play(Haptic.Select)
                        AppSettings.setLiquidGlassMode(LiquidGlassMode.ZENITH)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Engine-specific settings with smooth crossfade animation
        AnimatedContent(
            targetState = liquidGlassMode,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "glassEngineSettings",
        ) { mode ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (mode) {
                    LiquidGlassMode.LEGACY -> {
                        SettingsGroup(
                            header = "Legacy Glass",
                            footer = "Lightweight BitChord glass controls for smooth performance on every device.",
                        ) {
                            SettingsRow(
                                icon = Icons.Rounded.Speed,
                                title = "Lightweight Frost Mode",
                                subtitle = "Skip lens refraction and frost the backdrop instead",
                                enabled = engineEnabled,
                                trailing = {
                                    IosSwitch(
                                        checked = glassPerformance,
                                        onCheckedChange = AppSettings::setGlassPerformance,
                                        enabled = engineEnabled,
                                    )
                                },
                                onClick = { if (engineEnabled) AppSettings.setGlassPerformance(!glassPerformance) },
                            )
                            RowDivider()
                            SettingsRow(
                                icon = SfIcons.AutoAwesome,
                                title = "Ultra Smooth 60 FPS",
                                subtitle = "Low-resolution translucent blur with minimal GPU load",
                                enabled = engineEnabled,
                                trailing = {
                                    IosSwitch(
                                        checked = glassUltraSmooth,
                                        onCheckedChange = AppSettings::setGlassUltraSmooth,
                                        enabled = engineEnabled,
                                    )
                                },
                                onClick = { if (engineEnabled) AppSettings.setGlassUltraSmooth(!glassUltraSmooth) },
                            )
                        }
                    }

                    LiquidGlassMode.ADVANCED -> {
                        SettingsGroup(
                            header = "Glasmio Glass",
                            footer = "Clean optical tuning for Glasmio Liquid Glass.",
                        ) {
                            GlasmioSettingSliderRow(
                                icon = LiquidGlassIcons.LiquidDrop,
                                title = "Glass Style",
                                subtitle = "Clear to Tinted optical diffusion",
                                valueText = glassDiffusionLabel(glassDiffusion),
                                value = glassDiffusion,
                                valueRange = 0f..1f,
                                enabled = engineEnabled,
                                backdrop = sliderBackdrop,
                                onValueChange = AppSettings::setGlassDiffusion,
                            )
                            RowDivider()
                            GlasmioSettingSliderRow(
                                icon = LiquidGlassIcons.OpacityChecker,
                                title = "Tint Strength",
                                subtitle = "Surface wash opacity",
                                valueText = pct(glassTintStrength),
                                value = glassTintStrength,
                                valueRange = AppSettings.MIN_GLASS_TINT_STRENGTH..AppSettings.MAX_GLASS_TINT_STRENGTH,
                                enabled = engineEnabled,
                                backdrop = sliderBackdrop,
                                onValueChange = AppSettings::setGlassTintStrength,
                            )
                            RowDivider()
                            GlasmioSettingSliderRow(
                                icon = LiquidGlassIcons.BlurRadius,
                                title = "Blur Strength",
                                subtitle = "Backdrop frost intensity",
                                valueText = pct(glassBlurStrength),
                                value = glassBlurStrength,
                                valueRange = AppSettings.MIN_GLASS_BLUR_STRENGTH..AppSettings.MAX_GLASS_BLUR_STRENGTH,
                                enabled = engineEnabled,
                                backdrop = sliderBackdrop,
                                onValueChange = AppSettings::setGlassBlurStrength,
                            )
                            RowDivider()
                            GlasmioSettingSliderRow(
                                icon = LiquidGlassIcons.LensRefraction,
                                title = "Refraction",
                                subtitle = "Edge lens distortion amount",
                                valueText = pct(glassRefractionStrength),
                                value = glassRefractionStrength,
                                valueRange = AppSettings.MIN_GLASS_REFRACTION_STRENGTH..AppSettings.MAX_GLASS_REFRACTION_STRENGTH,
                                enabled = engineEnabled,
                                backdrop = sliderBackdrop,
                                onValueChange = AppSettings::setGlassRefractionStrength,
                            )
                            RowDivider()
                            SettingsRow(
                                icon = LiquidGlassIcons.ColorSwatchIcon,
                                title = "Surface Tint Color",
                                subtitle = if (surfaceTintInt == 0) "Default theme tint" else "Custom tint",
                                enabled = engineEnabled,
                                trailing = { ColorSwatch(surfaceTintColor) },
                                onClick = { if (engineEnabled) showTintPicker = true },
                            )
                        }
                    }

                    LiquidGlassMode.ZENITH -> {
                        // Easy-to-navigate 4-section selector for all 1:1 Zenith customization
                        SettingsGroup(
                            header = "Zenith Customization",
                            footer = "All 1:1 Zenith Liquid Glass controls grouped into quick sections.",
                        ) {
                            SegmentedControl(
                                options = listOf("Presets", "Surface", "Indicator", "Nav Bar"),
                                selectedIndex = zenithTab,
                                onSelect = {
                                    haptics.play(Haptic.Tap)
                                    zenithTab = it
                                },
                                enabled = engineEnabled,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            )
                        }

                        AnimatedContent(
                            targetState = zenithTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "zenithSubTab",
                        ) { tab ->
                            Column(Modifier.fillMaxWidth()) {
                                when (tab) {
                                    0 -> ZenithPresetsTab(
                                        clarity = zenithClarity,
                                        frosted = zenithFrosted,
                                        custom = zenithCustom,
                                        indicator = zenithIndicator,
                                        bar = zenithBar,
                                        userPresets = zenithUserPresets,
                                        enabled = engineEnabled,
                                        sliderBackdrop = sliderBackdrop,
                                        onSaveNew = { showSavePresetSheet = true },
                                        onImport = { showImportPresetSheet = true },
                                        onCopyCode = { preset ->
                                            val code = ZenithGlassSettings.exportUserPreset(preset)
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Zenith Glass Preset", code))
                                            Toast.makeText(context, "Preset code copied", Toast.LENGTH_SHORT).show()
                                        },
                                    )

                                    1 -> ZenithSurfaceTab(
                                        custom = zenithCustom,
                                        bar = zenithBar,
                                        frosted = zenithFrosted,
                                        api33 = api33,
                                        enabled = engineEnabled,
                                        sliderBackdrop = sliderBackdrop,
                                    )

                                    2 -> ZenithIndicatorTab(
                                        indicator = zenithIndicator,
                                        frosted = zenithFrosted,
                                        api33 = api33,
                                        enabled = engineEnabled,
                                        sliderBackdrop = sliderBackdrop,
                                    )

                                    3 -> ZenithNavBarTab(
                                        bar = zenithBar,
                                        enabled = engineEnabled,
                                        sliderBackdrop = sliderBackdrop,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Shared Top Bar & Blur section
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
                    valueText = pct(progressiveBlurDepth),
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
                    valueText = pct(progressiveBlurLength),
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
                label = if (liquidGlassMode == LiquidGlassMode.ZENITH) {
                    "Reset All Zenith Glass Settings"
                } else {
                    "Reset Liquid Glass Defaults"
                },
                onClick = {
                    haptics.play(Haptic.Tap)
                    if (liquidGlassMode == LiquidGlassMode.ZENITH) {
                        ZenithGlassSettings.resetAll()
                    } else {
                        AppSettings.resetAdvancedLiquidGlass()
                    }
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

    if (showSavePresetSheet) {
        ZenithPresetInputSheet(
            title = "Save Zenith Preset",
            placeholder = "Preset name (max 24 chars)",
            actionLabel = "Save",
            onDismiss = { showSavePresetSheet = false },
            onConfirm = { name ->
                val ok = ZenithGlassSettings.saveUserPreset(name)
                Toast.makeText(
                    context,
                    if (ok) "Preset saved" else "Could not save preset (empty or max 20 reached)",
                    Toast.LENGTH_SHORT,
                ).show()
                if (ok) showSavePresetSheet = false
            },
        )
    }

    if (showImportPresetSheet) {
        ZenithPresetInputSheet(
            title = "Import Zenith Preset",
            placeholder = "Paste zenith-glass:v1:... code",
            actionLabel = "Import",
            onDismiss = { showImportPresetSheet = false },
            onConfirm = { code ->
                val msg = when (ZenithGlassSettings.importUserPreset(code)) {
                    GlassImportResult.OK -> "Preset imported"
                    GlassImportResult.FULL -> "Preset list is full (max 20)"
                    GlassImportResult.INVALID -> "Invalid Zenith preset code"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                showImportPresetSheet = false
            },
        )
    }
}

@Composable
private fun EngineChoiceTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ZenithPresetsTab(
    clarity: GlassClarity,
    frosted: Boolean,
    custom: GlassCustom,
    indicator: com.music.storm.data.settings.GlassIndicator,
    bar: GlassBarLayout,
    userPresets: List<com.music.storm.data.settings.GlassUserPreset>,
    enabled: Boolean,
    sliderBackdrop: Backdrop,
    onSaveNew: () -> Unit,
    onImport: () -> Unit,
    onCopyCode: (com.music.storm.data.settings.GlassUserPreset) -> Unit,
) {
    SettingsGroup(
        header = "Clarity & Performance",
        footer = "Drag between Clear, Balanced and Frosted. Surface sliders fine-tune on top of this preset.",
    ) {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LiquidDrop,
            title = "Glass Clarity",
            subtitle = when {
                clarity.level <= 0.05f -> "Clear"
                abs(clarity.level - 0.5f) < 0.05f -> "Balanced"
                clarity.level >= 0.95f -> "Frosted"
                else -> "Custom clarity"
            },
            valueText = pct(clarity.level),
            value = clarity.level,
            valueRange = 0f..1f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = ZenithGlassSettings::setGlassClarity,
        )
        SegmentedControl(
            options = listOf("Clear", "Balanced", "Frosted"),
            selectedIndex = when {
                clarity.level < 0.25f -> 0
                clarity.level < 0.75f -> 1
                else -> 2
            },
            onSelect = { idx ->
                ZenithGlassSettings.setGlassClarity(
                    when (idx) {
                        0 -> GlassClarity.CLEAR_LEVEL
                        1 -> GlassClarity.BALANCED_LEVEL
                        else -> GlassClarity.FROSTED_LEVEL
                    },
                )
            },
            enabled = enabled,
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.BlurOn,
            title = "Lightweight Glass",
            subtitle = "No lens and no shadow — lighter on GPU",
            enabled = enabled,
            trailing = {
                IosSwitch(
                    checked = frosted,
                    onCheckedChange = ZenithGlassSettings::setFrostedGlass,
                    enabled = enabled,
                )
            },
            onClick = { if (enabled) ZenithGlassSettings.setFrostedGlass(!frosted) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = Icons.Rounded.Speed,
            title = "Render Quality",
            subtitle = "Higher quality is sharper but uses more GPU",
            valueText = pct(custom.quality),
            value = custom.quality,
            valueRange = 0.5f..1.5f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(quality = it)) },
        )
    }

    SettingsGroup(header = "Ready-Made Presets") {
        GlassPreset.entries.forEachIndexed { idx, preset ->
            if (idx > 0) RowDivider()
            val active = preset.matches(clarity.level, custom, indicator, frosted)
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                title = preset.label,
                trailing = {
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                enabled = enabled,
                onClick = { if (enabled) ZenithGlassSettings.applyPreset(preset) },
            )
        }
    }

    SettingsGroup(
        header = "My Presets",
        footer = "Save, share or import Zenith glass codes (zenith-glass:v1:...).",
    ) {
        userPresets.forEach { preset ->
            val active = preset.matches(clarity.level, frosted, custom, indicator, bar)
            SettingsRow(
                icon = LiquidGlassIcons.PresetPanes,
                title = preset.name,
                enabled = enabled,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { onCopyCode(preset) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Share preset",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { ZenithGlassSettings.deleteUserPreset(preset.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete preset",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                onClick = { if (enabled) ZenithGlassSettings.applyUserPreset(preset) },
            )
            RowDivider()
        }
        SettingsRow(
            icon = Icons.Rounded.Save,
            title = "Save Current as Preset",
            enabled = enabled,
            onClick = onSaveNew,
        )
        RowDivider()
        SettingsRow(
            icon = Icons.Rounded.Download,
            title = "Import Preset from Code",
            enabled = enabled,
            onClick = onImport,
        )
    }
}

@Composable
private fun ZenithSurfaceTab(
    custom: GlassCustom,
    bar: GlassBarLayout,
    frosted: Boolean,
    api33: Boolean,
    enabled: Boolean,
    sliderBackdrop: Backdrop,
) {
    val lensEnabled = enabled && !frosted && api33
    SettingsGroup(header = "Blur & Color") {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.BlurRadius,
            title = "Blur Strength",
            valueText = pct(custom.blur),
            value = custom.blur,
            valueRange = 0f..2.5f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(blur = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.ColorSwatchIcon,
            title = "Color Vibrancy",
            valueText = pct(custom.saturation),
            value = custom.saturation,
            valueRange = 0f..2.5f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(saturation = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.OpacityChecker,
            title = "Tint Opacity",
            valueText = pct(custom.tint),
            value = custom.tint,
            valueRange = 0f..2.5f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(tint = it)) },
        )
    }

    SettingsGroup(
        header = "Refraction",
        footer = "Refraction and rainbow edge require Android 13+ and are off in Lightweight Glass.",
    ) {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Refraction Strength",
            valueText = pct(custom.refraction),
            value = custom.refraction,
            valueRange = 0f..2.5f,
            enabled = lensEnabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(refraction = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Refraction Width",
            valueText = pct(custom.refractionWidth),
            value = custom.refractionWidth,
            valueRange = 0.2f..2.5f,
            enabled = lensEnabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(refractionWidth = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = Icons.Rounded.AutoAwesome,
            title = "Rainbow Edge",
            subtitle = "Chromatic aberration along edges",
            valueText = if (custom.rainbow < 0f) "Auto" else pct(custom.rainbow),
            value = if (custom.rainbow < 0f) 0f else custom.rainbow,
            valueRange = 0f..3f,
            enabled = lensEnabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(rainbow = it)) },
        )
        RowDivider()
        SettingsRow(
            icon = LiquidGlassIcons.LiquidDrop,
            title = "Depth Effect",
            subtitle = "Bends light toward the center of the glass",
            enabled = lensEnabled,
            trailing = {
                IosSwitch(
                    checked = custom.depth,
                    onCheckedChange = { ZenithGlassSettings.setGlassCustom(custom.copy(depth = it)) },
                    enabled = lensEnabled,
                )
            },
            onClick = { if (lensEnabled) ZenithGlassSettings.setGlassCustom(custom.copy(depth = !custom.depth)) },
        )
    }

    SettingsGroup(header = "Edge & Shadow") {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.SpecularRim,
            title = "Edge Highlight",
            valueText = pct(custom.rim),
            value = custom.rim,
            valueRange = 0f..1f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(rim = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.OpacityChecker,
            title = "Shadow",
            valueText = pct(custom.shadow),
            value = custom.shadow,
            valueRange = 0f..3f,
            enabled = enabled && !frosted,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassCustom(custom.copy(shadow = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Bar Edge Depth",
            valueText = pct(bar.edgeDepth),
            value = bar.edgeDepth,
            valueRange = 1f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = {
                val snapped = (it * 20f).roundToInt() / 20f
                ZenithGlassSettings.setGlassBar(bar.copy(edgeDepth = snapped))
            },
        )
    }
}

@Composable
private fun ZenithIndicatorTab(
    indicator: com.music.storm.data.settings.GlassIndicator,
    frosted: Boolean,
    api33: Boolean,
    enabled: Boolean,
    sliderBackdrop: Backdrop,
) {
    val lensActive = enabled && !frosted && api33
    SettingsGroup(header = "Indicator at Rest") {
        SettingsRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Curved Edge at Rest",
            subtitle = "Keep the lens bend while idle",
            enabled = lensActive,
            trailing = {
                IosSwitch(
                    checked = indicator.restLens,
                    onCheckedChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(restLens = it)) },
                    enabled = lensActive,
                )
            },
            onClick = { if (lensActive) ZenithGlassSettings.setGlassIndicator(indicator.copy(restLens = !indicator.restLens)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Rest Refraction Strength",
            valueText = pct(indicator.restRefraction),
            value = indicator.restRefraction,
            valueRange = 0f..2.5f,
            enabled = lensActive && indicator.restLens,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(restRefraction = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Rest Refraction Width",
            valueText = pct(indicator.restRefractionWidth),
            value = indicator.restRefractionWidth,
            valueRange = 0.2f..2.5f,
            enabled = lensActive && indicator.restLens,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(restRefractionWidth = it)) },
        )
    }

    SettingsGroup(header = "Indicator While Moving") {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Lifted Refraction Strength",
            valueText = pct(indicator.liftRefraction),
            value = indicator.liftRefraction,
            valueRange = 0f..2.5f,
            enabled = lensActive,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(liftRefraction = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.LensRefraction,
            title = "Lifted Refraction Width",
            valueText = pct(indicator.liftRefractionWidth),
            value = indicator.liftRefractionWidth,
            valueRange = 0.2f..2.5f,
            enabled = lensActive,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(liftRefractionWidth = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = Icons.Rounded.AutoAwesome,
            title = "Lifted Rainbow Edge",
            valueText = pct(indicator.rainbow),
            value = indicator.rainbow,
            valueRange = 0f..3f,
            enabled = lensActive,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(rainbow = it)) },
        )
        RowDivider()
        SettingsRow(
            icon = LiquidGlassIcons.LiquidDrop,
            title = "Depth Effect",
            enabled = lensActive,
            trailing = {
                IosSwitch(
                    checked = indicator.depth,
                    onCheckedChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(depth = it)) },
                    enabled = lensActive,
                )
            },
            onClick = { if (lensActive) ZenithGlassSettings.setGlassIndicator(indicator.copy(depth = !indicator.depth)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Animation,
            title = "Lift Size",
            valueText = pct(indicator.lift),
            value = indicator.lift,
            valueRange = 0f..2f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(lift = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Animation,
            title = "Icon Zoom While Lifted",
            valueText = pct(indicator.iconLift),
            value = indicator.iconLift,
            valueRange = 0f..2f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(iconLift = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Animation,
            title = "Stretch While Moving",
            valueText = pct(indicator.squash),
            value = indicator.squash,
            valueRange = 0f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(squash = it)) },
        )
    }

    SettingsGroup(header = "Indicator Surface") {
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.BlurRadius,
            title = "Indicator Blur",
            valueText = pct(indicator.blur),
            value = indicator.blur,
            valueRange = 0f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(blur = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.ColorSwatchIcon,
            title = "Indicator Vibrancy",
            valueText = pct(indicator.saturation),
            value = indicator.saturation,
            valueRange = 0f..2.5f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(saturation = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Brightness,
            title = "Indicator Brightness",
            valueText = pct(indicator.brightness),
            value = indicator.brightness,
            valueRange = 0f..4f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(brightness = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.OpacityChecker,
            title = "Indicator Fill Opacity",
            valueText = pct(indicator.fill),
            value = indicator.fill,
            valueRange = 0f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(fill = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.SpecularRim,
            title = "Indicator Edge Highlight",
            valueText = pct(indicator.rim),
            value = indicator.rim,
            valueRange = 0f..2f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(rim = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.OpacityChecker,
            title = "Indicator Inner Shadow",
            valueText = pct(indicator.innerShadow),
            value = indicator.innerShadow,
            valueRange = 0f..2f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(innerShadow = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.BlurRadius,
            title = "Inner Shadow Spread",
            valueText = pct(indicator.innerRadius),
            value = indicator.innerRadius,
            valueRange = 0f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(innerRadius = it)) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = LiquidGlassIcons.OpacityChecker,
            title = "Lifted Shadow",
            valueText = pct(indicator.shadow),
            value = indicator.shadow,
            valueRange = 0f..3f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassIndicator(indicator.copy(shadow = it)) },
        )
    }
}

@Composable
private fun ZenithNavBarTab(
    bar: GlassBarLayout,
    enabled: Boolean,
    sliderBackdrop: Backdrop,
) {
    SettingsGroup(header = "Tabs") {
        GlasmioSettingSliderRow(
            icon = SfIcons.Apps,
            title = "Icon Size",
            valueText = dpText(bar.tabIconSize),
            value = bar.tabIconSize,
            valueRange = 16f..36f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(tabIconSize = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Tab Vertical Padding",
            valueText = dpText(bar.tabPadding),
            value = bar.tabPadding,
            valueRange = 0f..14f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(tabPadding = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Icon to Label Gap",
            valueText = dpText(bar.labelGap),
            value = bar.labelGap,
            valueRange = 0f..8f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(labelGap = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Selection Inset",
            valueText = dpText(bar.pillInset),
            value = bar.pillInset,
            valueRange = 0f..12f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(pillInset = snapHalf(it))) },
        )
    }

    SettingsGroup(header = "Mini Player") {
        GlasmioSettingSliderRow(
            icon = SfIcons.PlayCircle,
            title = "Player Height",
            valueText = dpText(bar.playerHeight),
            value = bar.playerHeight,
            valueRange = 32f..64f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(playerHeight = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Fullscreen,
            title = "Artwork Size",
            valueText = dpText(bar.playerArt),
            value = bar.playerArt,
            valueRange = 20f..48f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(playerArt = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Font,
            title = "Title Text Size",
            valueText = spText(bar.playerTitleSize),
            value = bar.playerTitleSize,
            valueRange = 10f..18f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(playerTitleSize = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Font,
            title = "Artist Text Size",
            valueText = spText(bar.playerArtistSize),
            value = bar.playerArtistSize,
            valueRange = 9f..16f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(playerArtistSize = snapHalf(it))) },
        )
    }

    SettingsGroup(header = "Spacing & Position") {
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Gap Between Player & Tabs",
            valueText = dpText(bar.componentGap),
            value = bar.componentGap,
            valueRange = 0f..24f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(componentGap = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Side Margin",
            valueText = dpText(bar.sideMargin),
            value = bar.sideMargin,
            valueRange = 0f..48f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(sideMargin = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Distance from Bottom",
            valueText = dpText(bar.bottomLift),
            value = bar.bottomLift,
            valueRange = 0f..48f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(bottomLift = snapHalf(it))) },
        )
    }

    SettingsGroup(header = "Collapsed (While Scrolling)") {
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Collapsed Side Margin",
            valueText = dpText(bar.inlineGutter),
            value = bar.inlineGutter,
            valueRange = 0f..64f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(inlineGutter = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Spacing Between Items",
            valueText = dpText(bar.inlineGap),
            value = bar.inlineGap,
            valueRange = 0f..32f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(inlineGap = snapHalf(it))) },
        )
        RowDivider()
        GlasmioSettingSliderRow(
            icon = SfIcons.Tune,
            title = "Vertical Offset",
            valueText = dpText(bar.inlineLift),
            value = bar.inlineLift,
            valueRange = 0f..24f,
            enabled = enabled,
            backdrop = sliderBackdrop,
            onValueChange = { ZenithGlassSettings.setGlassBar(bar.copy(inlineLift = snapHalf(it))) },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Tune,
            title = "Reset Nav Bar Size",
            enabled = enabled,
            onClick = { if (enabled) ZenithGlassSettings.resetGlassBar() },
        )
    }
}

@Composable
private fun ZenithPresetInputSheet(
    title: String,
    placeholder: String,
    actionLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        backdrop = LocalBlurBackdrop.current,
        visible = true,
        fitContent = true,
        alwaysGlass = true,
        title = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            PillTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = placeholder,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = input.isNotBlank()) { onConfirm(input) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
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
