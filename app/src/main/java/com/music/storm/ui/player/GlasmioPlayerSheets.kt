package com.music.storm.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import com.music.storm.data.lyrics.LyricsSource
import com.music.storm.sharedui.resources.choose_lyrics_provider
import com.music.storm.sharedui.resources.lyrics_provider_current
import com.music.storm.sharedui.resources.lyrics_provider_fetching
import com.music.storm.sharedui.resources.lyrics_provider_found
import com.music.storm.sharedui.resources.lyrics_provider_not_fetched
import com.music.storm.sharedui.resources.lyrics_provider_not_found
import com.music.storm.ui.LyricsProviderState
import com.music.storm.ui.components.IosMenuPopover
import com.music.storm.ui.components.IosMenuRow
import com.music.storm.ui.components.IosMenuSeparator
import dev.chrisbanes.haze.HazeState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.playback.smart.AutomixModels
import com.music.storm.sharedui.resources.Res
import com.music.storm.sharedui.resources.audio_output
import com.music.storm.sharedui.resources.audio_output_playing
import com.music.storm.sharedui.resources.audio_pipeline
import com.music.storm.sharedui.resources.cast
import com.music.storm.sharedui.resources.cast_casting
import com.music.storm.sharedui.resources.cast_connecting
import com.music.storm.sharedui.resources.cast_row_subtitle
import com.music.storm.sharedui.resources.karaoke_device_too_slow
import com.music.storm.sharedui.resources.karaoke_failed
import com.music.storm.sharedui.resources.karaoke_not_on_output
import com.music.storm.sharedui.resources.karaoke_preparing
import com.music.storm.sharedui.resources.karaoke_stem_bass
import com.music.storm.sharedui.resources.karaoke_stem_drums
import com.music.storm.sharedui.resources.karaoke_stem_other
import com.music.storm.sharedui.resources.karaoke_stem_vocals
import com.music.storm.sharedui.resources.watch_output
import com.music.storm.sharedui.resources.watch_output_subtitle
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioVolumeSlider
import io.github.neoruaa.glasmio.ui.LocalIosSheetBackdrop
import io.github.neoruaa.glasmio.ui.LocalPlayerGlasmioBackdrop
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val SheetGroupShape = ContinuousRoundedRectangle(26.dp)
private val SheetCellBg = Color.White.copy(alpha = 0.08f)
private val SheetCellActiveBg = Color.White.copy(alpha = 0.14f)
private val SheetCellBorder = Color.White.copy(alpha = 0.14f)
private val SheetDividerColor = Color.White.copy(alpha = 0.09f)

/**
 * Thick Glasmio Liquid Glass Audio Output sheet built directly on [GlasmioBottomSheet] and
 * [GlasmioVolumeSlider], sampling the live player backdrop.
 */
@Composable
fun GlasmioAudioOutputSheet(
    accountName: String?,
    onDismiss: () -> Unit,
    onOpenPipeline: () -> Unit,
    onOpenCast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outputs = PlayerPlatform.host.rememberAudioOutputs()
    val cast by PlayerPlatform.host.castState.collectAsStateWithLifecycle()
    val watch by PlayerPlatform.host.watchOutput.collectAsStateWithLifecycle()
    val outputFormat by PlayerPlatform.host.outputFormat.collectAsStateWithLifecycle()
    val system = PlayerPlatform.host.volume
    val systemLevel by system.level.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val currentColors = LocalGlassColors.current
    val darkGlassColors = remember(currentColors.accent) {
        defaultGlassColors(isDark = true, accent = currentColors.accent)
    }
    val playerBackdrop = LocalPlayerGlasmioBackdrop.current ?: LocalBlurBackdrop.current

    var volumeLevel by remember(system) { mutableFloatStateOf(systemLevel) }
    var draggingVolume by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { PlayerPlatform.host.refreshWatchOutput() }
    LaunchedEffect(systemLevel) {
        if (!draggingVolume) volumeLevel = systemLevel
    }
    LaunchedEffect(outputs) {
        repeat(4) {
            if (!draggingVolume) system.refresh()
            delay(250L)
        }
    }

    CompositionLocalProvider(LocalGlassColors provides darkGlassColors) {
        GlasmioBottomSheet(
            onDismissRequest = onDismiss,
            modifier = modifier,
            skipPartiallyExpanded = true,
            backdrop = playerBackdrop,
            visible = true,
            fitContent = true,
            title = stringResource(Res.string.audio_output),
        ) {
            val sheetBackdrop = LocalIosSheetBackdrop.current ?: emptyBackdrop()
            CompositionLocalProvider(LocalGlassBackdrop provides sheetBackdrop) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 6.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.audio_output),
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }

                    // Grouped devices platter (Glasmio thick rounded group)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SheetGroupShape)
                            .background(SheetCellBg)
                            .border(0.75.dp, SheetCellBorder, SheetGroupShape),
                    ) {
                        var rowCount = 0
                        outputs.forEach { device ->
                            if (rowCount++ > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    thickness = 0.5.dp,
                                    color = SheetDividerColor,
                                )
                            }
                            GlasmioOutputDeviceRow(
                                icon = outputIconFor(device),
                                title = outputLabel(device, accountName),
                                subtitle = if (device.isActive) stringResource(Res.string.audio_output_playing) else null,
                                active = device.isActive,
                                showChevron = false,
                                onClick = {
                                    if (!device.isActive) {
                                        haptics.play(Haptic.Select)
                                        PlayerPlatform.host.selectAudioOutput(device.id)
                                    }
                                },
                            )
                        }
                        if (watch.available || watch.active) {
                            if (rowCount++ > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    thickness = 0.5.dp,
                                    color = SheetDividerColor,
                                )
                            }
                            GlasmioOutputDeviceRow(
                                icon = Icons.Rounded.Watch,
                                title = watch.name?.takeIf(String::isNotBlank) ?: stringResource(Res.string.watch_output),
                                subtitle = stringResource(
                                    if (watch.active) Res.string.audio_output_playing else Res.string.watch_output_subtitle,
                                ),
                                active = watch.active,
                                showChevron = false,
                                onClick = {
                                    if (!watch.active) {
                                        haptics.play(Haptic.Select)
                                        PlayerPlatform.host.selectWatchOutput()
                                    }
                                },
                            )
                        }
                        if (cast.supported) {
                            if (rowCount++ > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    thickness = 0.5.dp,
                                    color = SheetDividerColor,
                                )
                            }
                            val casting = cast.connectedName != null
                            GlasmioOutputDeviceRow(
                                icon = if (casting) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                title = cast.connectedName ?: stringResource(Res.string.cast),
                                subtitle = stringResource(
                                    when {
                                        cast.connecting -> Res.string.cast_connecting
                                        casting -> Res.string.cast_casting
                                        else -> Res.string.cast_row_subtitle
                                    },
                                ),
                                active = casting,
                                showChevron = true,
                                onClick = {
                                    haptics.play(Haptic.Select)
                                    onDismiss()
                                    onOpenCast()
                                },
                            )
                        }
                    }

                    // Thick Glasmio filled iOS volume capsule (52dp)
                    GlasmioVolumeSlider(
                        value = volumeLevel,
                        onValueChange = { next ->
                            draggingVolume = true
                            volumeLevel = next
                            system.set(next)
                        },
                        onValueChangeFinished = { draggingVolume = false },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Audio Pipeline grouped platter
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SheetGroupShape)
                            .background(SheetCellBg)
                            .border(0.75.dp, SheetCellBorder, SheetGroupShape),
                    ) {
                        GlasmioOutputDeviceRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = stringResource(Res.string.audio_pipeline),
                            subtitle = outputFormat.summary.ifBlank { "16-bit PCM" },
                            active = false,
                            showChevron = true,
                            onClick = {
                                haptics.play(Haptic.Select)
                                onOpenPipeline()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlasmioOutputDeviceRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    active: Boolean,
    showChevron: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) SheetCellActiveBg else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color(0xFF141416) else Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 16.sp,
                ),
                color = Color.White.copy(alpha = if (active) 1f else 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.60f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active && !showChevron) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        } else if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.42f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Thick Glasmio Liquid Glass Karaoke mixer sheet built on the exact same [GlasmioBottomSheet]
 * container as [GlasmioAudioOutputSheet], with [GlasmioSwitch], [GlasmioSegmentedControl],
 * per-model download progress, and [GlasmioSlider] stem controls.
 */
@Composable
fun GlasmioKaraokeSheet(
    onDismiss: () -> Unit,
    onTouch: () -> Unit,
) {
    val context = LocalContext.current
    val settings = PlayerPlatform.host.settings
    val on by settings.karaokeEnabled.collectAsStateWithLifecycle()
    val status by settings.karaokeStatus.collectAsStateWithLifecycle()
    val progress by settings.karaokeProgress.collectAsStateWithLifecycle()
    val engineMode by settings.karaokeEngineMode.collectAsStateWithLifecycle()
    val mix by settings.karaokeMix.collectAsStateWithLifecycle()
    val unsupported by settings.karaokeUnsupported.collectAsStateWithLifecycle()
    val karaokeModelState by AutomixModels.karaokeState.collectAsStateWithLifecycle()
    val roformerModelState by AutomixModels.roformerState.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val currentColors = LocalGlassColors.current
    val darkGlassColors = remember(currentColors.accent) {
        defaultGlassColors(isDark = true, accent = currentColors.accent)
    }
    val playerBackdrop = LocalPlayerGlasmioBackdrop.current ?: LocalBlurBackdrop.current

    LaunchedEffect(Unit) {
        AutomixModels.install(context)
        onTouch()
    }

    val activeModelState = if (engineMode == 1) roformerModelState else karaokeModelState
    val isDownloadingModel = activeModelState is AutomixModels.State.Downloading
    val pct = (progress * 100f).roundToInt().coerceIn(0, 100)
    val animatedSepProgress by animateFloatAsState(
        targetValue = if (on) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f),
        label = "karaokeSheetSepProgress",
    )

    CompositionLocalProvider(LocalGlassColors provides darkGlassColors) {
        GlasmioBottomSheet(
            onDismissRequest = onDismiss,
            skipPartiallyExpanded = true,
            backdrop = playerBackdrop,
            visible = true,
            fitContent = true,
            title = "Karaoke",
        ) {
            // Non-recursive solid control backdrop prevents draw-invalidation feedback loops
            // between the sheet's exportedBackdrop and child Glasmio controls inside the Dialog.
            val controlBackdrop = rememberCanvasBackdrop { drawRect(Color(0xFF1F1F24)) }
            CompositionLocalProvider(LocalGlassBackdrop provides controlBackdrop) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 6.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header row: icon badge + title/status + GlasmioSwitch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (on) Color.White else Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MicExternalOn,
                                    contentDescription = null,
                                    tint = if (on) Color(0xFF141416) else Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Karaoke",
                                    style = IosTypography.title2,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val statusText = when {
                                    unsupported -> stringResource(Res.string.karaoke_device_too_slow)
                                    activeModelState is AutomixModels.State.Downloading -> {
                                        val dlPct = (activeModelState.fraction * 100f).roundToInt().coerceIn(0, 100)
                                        val dlMb = activeModelState.downloadedBytes / (1024L * 1024L)
                                        val totMb = (activeModelState.totalBytes / (1024L * 1024L)).coerceAtLeast(1L)
                                        "Downloading model · $dlPct% ($dlMb / $totMb MB)"
                                    }
                                    !on -> "Off"
                                    status == KaraokeStatus.NotOnThisOutput -> stringResource(Res.string.karaoke_not_on_output)
                                    status == KaraokeStatus.Failed -> stringResource(Res.string.karaoke_failed)
                                    status == KaraokeStatus.Preparing -> if (pct > 0) "Preparing · $pct%" else stringResource(Res.string.karaoke_preparing)
                                    pct >= 100 -> "Separated · 100%"
                                    else -> "Separating · $pct%"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.65f),
                                    maxLines = if (unsupported) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (!unsupported) {
                            Spacer(Modifier.width(10.dp))
                            GlasmioSwitch(
                                checked = on,
                                onCheckedChange = { next ->
                                    onTouch()
                                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                    if (next && !AutomixModels.isKaraokeModelReady) {
                                        AutomixModels.downloadKaraoke()
                                    }
                                    settings.setKaraokeEnabled(next)
                                },
                                backdrop = controlBackdrop,
                            )
                        }
                    }

                    // Model download progress OR live song separation progress bar
                    if (isDownloadingModel) {
                        val dl = activeModelState as AutomixModels.State.Downloading
                        val animDl by animateFloatAsState(
                            targetValue = dl.fraction.coerceIn(0.02f, 1f),
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f),
                            label = "karaokeSheetModelDl",
                        )
                        LiquidGlassProgressBar(
                            fraction = animDl,
                            accent = darkGlassColors.accent,
                        )
                    } else if (on && !unsupported && status != KaraokeStatus.Failed && status != KaraokeStatus.NotOnThisOutput) {
                        LiquidGlassProgressBar(
                            fraction = animatedSepProgress.coerceAtLeast(0.02f),
                            accent = Color.White,
                        )
                    }

                    // Inline download prompt if Storm 4-stem model isn't downloaded yet
                    if (!unsupported && activeModelState !is AutomixModels.State.Ready && activeModelState !is AutomixModels.State.Downloading) {
                        val modelTitle = "Download Storm Stem Model (~27 MB)"
                        val failed = activeModelState is AutomixModels.State.Failed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SheetGroupShape)
                                .background(darkGlassColors.accent.copy(alpha = 0.22f))
                                .border(0.75.dp, darkGlassColors.accent.copy(alpha = 0.45f), SheetGroupShape)
                                .clickable {
                                    onTouch()
                                    haptics.play(Haptic.Tap)
                                    AutomixModels.downloadKaraoke()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = modelTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                                if (failed) {
                                    Text(
                                        text = "Download failed — tap to retry",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFF8A80),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Grouped Glasmio stem mixer platter using genuine GlasmioSlider controls
                    if (!unsupported) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SheetGroupShape)
                                .background(SheetCellBg)
                                .border(0.75.dp, SheetCellBorder, SheetGroupShape)
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (engineMode == 1) {
                                GlasmioKaraokeStemRow(
                                    stem = KaraokeStem.Vocals,
                                    value = mix[KaraokeStem.Vocals],
                                    active = on,
                                    backdrop = controlBackdrop,
                                    onValueChange = { v ->
                                        onTouch()
                                        if (!on) settings.setKaraokeEnabled(true)
                                        settings.setKaraokeLevel(KaraokeStem.Vocals, v)
                                    },
                                )
                                val instLevel = ((mix.drums + mix.bass + mix.other) / 3f).coerceIn(0f, 1f)
                                GlasmioKaraokeStemRow(
                                    stem = KaraokeStem.Other,
                                    labelOverride = "Instrumental",
                                    value = instLevel,
                                    active = on,
                                    backdrop = controlBackdrop,
                                    onValueChange = { v ->
                                        onTouch()
                                        if (!on) settings.setKaraokeEnabled(true)
                                        settings.setKaraokeLevel(KaraokeStem.Drums, v)
                                        settings.setKaraokeLevel(KaraokeStem.Bass, v)
                                        settings.setKaraokeLevel(KaraokeStem.Other, v)
                                    },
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
                                    GlasmioKaraokeStemRow(
                                        stem = stem,
                                        value = mix[stem],
                                        active = on,
                                        backdrop = controlBackdrop,
                                        onValueChange = { v ->
                                            onTouch()
                                            if (!on) settings.setKaraokeEnabled(true)
                                            settings.setKaraokeLevel(stem, v)
                                        },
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

@Composable
private fun LiquidGlassProgressBar(
    fraction: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(Capsule())
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), Capsule()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                .fillMaxHeight()
                .clip(Capsule())
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.78f),
                            accent,
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun GlasmioKaraokeStemRow(
    stem: KaraokeStem,
    value: Float,
    active: Boolean,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    labelOverride: String? = null,
    onValueChange: (Float) -> Unit,
) {
    val label = labelOverride ?: stringResource(stem.labelRes())
    val haptics = rememberHaptics()
    var savedBeforeMute by remember { mutableFloatStateOf(1f) }
    val clamped = value.coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(Capsule())
                    .clickable {
                        haptics.play(Haptic.Tick)
                        if (clamped > 0.02f) {
                            savedBeforeMute = clamped
                            onValueChange(0f)
                        } else {
                            onValueChange(savedBeforeMute.coerceAtLeast(0.5f))
                        }
                    }
                    .padding(vertical = 2.dp),
            ) {
                Icon(
                    imageVector = stem.icon,
                    contentDescription = label,
                    tint = Color.White.copy(alpha = if (clamped > 0.02f && active) 0.96f else 0.45f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = if (active) 0.95f else 0.58f),
                )
            }
            Text(
                text = "${(clamped * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
        GlasmioSlider(
            value = clamped,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun KaraokeStem.labelRes(): StringResource = when (this) {
    KaraokeStem.Vocals -> Res.string.karaoke_stem_vocals
    KaraokeStem.Drums -> Res.string.karaoke_stem_drums
    KaraokeStem.Bass -> Res.string.karaoke_stem_bass
    KaraokeStem.Other -> Res.string.karaoke_stem_other
}

private fun outputIconFor(device: AudioOutputDevice): ImageVector = when (device.kind) {
    AudioOutputKind.PHONE -> Icons.Rounded.PhoneAndroid
    AudioOutputKind.WIRED -> Icons.Rounded.Headphones
    AudioOutputKind.USB -> Icons.Rounded.Usb
    AudioOutputKind.BLUETOOTH -> when (device.form) {
        BluetoothForm.BUDS -> Icons.Rounded.Earbuds
        BluetoothForm.HEADPHONES -> Icons.Rounded.Headphones
        BluetoothForm.SPEAKER -> Icons.Rounded.Speaker
        BluetoothForm.CAR -> Icons.Rounded.DirectionsCar
        BluetoothForm.UNKNOWN -> Icons.Rounded.Bluetooth
    }
    AudioOutputKind.HDMI -> Icons.Rounded.Tv
    AudioOutputKind.OTHER -> Icons.Rounded.Speaker
}

/**
 * 1:1 Glasmio Liquid Glass Lyrics Source sheet built on the exact same
 * [GlasmioBottomSheet] container and styling used in [AudioPipelineDialog] and
 * [GlasmioAudioOutputSheet].
 */
@Composable
fun GlasmioLyricsProviderSheet(
    currentSource: LyricsSource?,
    states: Map<LyricsSource, LyricsProviderState>,
    onSelect: (LyricsSource) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val savedOrder by PlayerPlatform.host.settings.lyricsSourceOrder.collectAsStateWithLifecycle()
    val sources = remember(savedOrder) { LyricsSource.ordered(savedOrder) }
    val haptics = rememberHaptics()
    var requestedSource by remember { mutableStateOf<LyricsSource?>(null) }
    LaunchedEffect(currentSource, requestedSource) {
        if (requestedSource != null && currentSource == requestedSource) onDismiss()
    }

    val currentColors = LocalGlassColors.current
    val darkGlassColors = remember(currentColors.accent) {
        defaultGlassColors(isDark = true, accent = currentColors.accent)
    }
    val sheetBackdrop = LocalPlayerGlasmioBackdrop.current ?: LocalBlurBackdrop.current
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.78f).dp.coerceIn(420.dp, 640.dp)

    CompositionLocalProvider(LocalGlassColors provides darkGlassColors) {
        GlasmioBottomSheet(
            onDismissRequest = onDismiss,
            modifier = modifier,
            skipPartiallyExpanded = true,
            backdrop = sheetBackdrop,
            visible = true,
            fitContent = true,
            alwaysGlass = true,
            title = stringResource(Res.string.choose_lyrics_provider),
        ) {
            val innerSheetBackdrop = LocalIosSheetBackdrop.current ?: emptyBackdrop()
            CompositionLocalProvider(LocalGlassBackdrop provides innerSheetBackdrop) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 6.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header matching AudioPipelineDialog 1:1
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.choose_lyrics_provider),
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = currentSource?.label ?: "Select a synced lyrics source",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f),
                        )
                    }

                    // Grouped Glasmio platter matching GlasmioAudioOutputSheet 1:1
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SheetGroupShape)
                            .background(SheetCellBg)
                            .border(0.75.dp, SheetCellBorder, SheetGroupShape),
                    ) {
                        sources.forEachIndexed { index, source ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    thickness = 0.5.dp,
                                    color = SheetDividerColor,
                                )
                            }
                            val state = states[source] ?: LyricsProviderState.NOT_FETCHED
                            val current = source == currentSource
                            val enabled = !current && state != LyricsProviderState.NOT_FOUND
                            val status = when {
                                current -> stringResource(Res.string.lyrics_provider_current)
                                state == LyricsProviderState.FOUND -> stringResource(Res.string.lyrics_provider_found)
                                state == LyricsProviderState.NOT_FOUND -> stringResource(Res.string.lyrics_provider_not_found)
                                state == LyricsProviderState.FETCHING -> stringResource(Res.string.lyrics_provider_fetching)
                                else -> stringResource(Res.string.lyrics_provider_not_fetched)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (current) SheetCellActiveBg else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = enabled,
                                    ) {
                                        haptics.play(Haptic.Select)
                                        val wasFound = state == LyricsProviderState.FOUND
                                        requestedSource = source
                                        onSelect(source)
                                        if (wasFound) onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (current) Color.White else Color.White.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        state == LyricsProviderState.FETCHING -> CircularProgressIndicator(
                                            color = if (current) Color(0xFF141416) else Color.White.copy(alpha = 0.85f),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        current || state == LyricsProviderState.FOUND -> Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (current) Color(0xFF141416) else Color.White.copy(alpha = 0.86f),
                                            modifier = Modifier.size(22.dp),
                                        )
                                        state == LyricsProviderState.NOT_FOUND -> Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.42f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.76f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = source.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 16.sp,
                                        ),
                                        color = Color.White.copy(alpha = if (current) 1f else 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = status,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.60f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (current) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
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

/**
 * 1:1 Glasmio Liquid Glass menu popover for the right-side Lyrics button,
 * driven directly by [IosMenuPopover] (Glasmio V2 CASDF/AGSL liquid morph motion)
 * with [GlasmioSwitch] toggles for Translation, Romanization, and Karaoke.
 */
@Composable
fun GlasmioLyricsToolsMenu(
    open: Boolean,
    anchor: Rect?,
    hazeState: HazeState?,
    lyricsSource: LyricsSource?,
    hasLyrics: Boolean,
    karaokeFeature: Boolean,
    showingTranslation: Boolean,
    translationLoading: Boolean,
    translationSameLanguage: Boolean,
    onToggleTranslation: () -> Unit,
    showingRomanization: Boolean,
    romanizationLoading: Boolean,
    romanizationSameLanguage: Boolean,
    onToggleRomanization: () -> Unit,
    onOpenLyricsProviders: (() -> Unit)?,
    onOpenLyricsOffset: (() -> Unit)?,
    onDismiss: () -> Unit,
    onTouch: () -> Unit,
) {
    val context = LocalContext.current
    val settings = PlayerPlatform.host.settings
    val karaokeOn by settings.karaokeEnabled.collectAsStateWithLifecycle()
    val karaokeStatus by settings.karaokeStatus.collectAsStateWithLifecycle()
    val karaokeProgress by settings.karaokeProgress.collectAsStateWithLifecycle()
    val karaokeEngineMode by settings.karaokeEngineMode.collectAsStateWithLifecycle()
    val karaokeMix by settings.karaokeMix.collectAsStateWithLifecycle()
    val karaokeUnsupported by settings.karaokeUnsupported.collectAsStateWithLifecycle()
    val lyricsOffsetMs by settings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val controlBackdrop = rememberCanvasBackdrop { drawRect(Color(0xFF1F1F24)) }

    IosMenuPopover(
        item = if (open) Unit else null,
        anchor = anchor,
        onDismiss = onDismiss,
        hazeState = hazeState,
        forceDark = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (onOpenLyricsProviders != null) {
                IosMenuRow(
                    label = "Lyrics Source",
                    description = lyricsSource?.label ?: "Select provider",
                    icon = Icons.Rounded.Lyrics,
                    onClick = onOpenLyricsProviders,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
            if (onOpenLyricsOffset != null) {
                val offsetLabel = when {
                    lyricsOffsetMs > 0 -> "+${lyricsOffsetMs} ms"
                    lyricsOffsetMs < 0 -> "${lyricsOffsetMs} ms"
                    else -> "0 ms"
                }
                IosMenuRow(
                    label = "Lyrics Timing",
                    value = offsetLabel,
                    icon = Icons.Rounded.Tune,
                    onClick = onOpenLyricsOffset,
                )
            }
            if (onOpenLyricsProviders != null || onOpenLyricsOffset != null) {
                IosMenuSeparator()
            }

            // Translation switch row
            IosMenuRow(
                label = "Translation",
                description = when {
                    translationLoading -> "Translating…"
                    showingTranslation -> "Showing below lyrics"
                    translationSameLanguage -> "Already in your language"
                    else -> null
                },
                icon = Icons.Rounded.Translate,
                enabled = hasLyrics && !translationSameLanguage,
                onClick = {
                    onTouch()
                    onToggleTranslation()
                },
                trailing = {
                    GlasmioSwitch(
                        checked = showingTranslation,
                        onCheckedChange = {
                            onTouch()
                            onToggleTranslation()
                        },
                        enabled = hasLyrics && !translationSameLanguage,
                        backdrop = controlBackdrop,
                    )
                },
            )

            // Romanization switch row
            IosMenuRow(
                label = "Romanization",
                description = when {
                    romanizationLoading -> "Romanizing…"
                    showingRomanization -> "Showing pronunciation"
                    romanizationSameLanguage -> "Already romanized"
                    else -> null
                },
                icon = Icons.Rounded.Language,
                enabled = hasLyrics && !romanizationSameLanguage,
                onClick = {
                    onTouch()
                    onToggleRomanization()
                },
                trailing = {
                    GlasmioSwitch(
                        checked = showingRomanization,
                        onCheckedChange = {
                            onTouch()
                            onToggleRomanization()
                        },
                        enabled = hasLyrics && !romanizationSameLanguage,
                        backdrop = controlBackdrop,
                    )
                },
            )

            // Karaoke switch row + inline stem sliders when enabled
            if (karaokeFeature) {
                IosMenuSeparator()
                val pct = (karaokeProgress * 100f).roundToInt().coerceIn(0, 100)
                val karaokeSubtitle = when {
                    karaokeUnsupported -> stringResource(Res.string.karaoke_device_too_slow)
                    !karaokeOn -> null
                    karaokeStatus == KaraokeStatus.NotOnThisOutput -> stringResource(Res.string.karaoke_not_on_output)
                    karaokeStatus == KaraokeStatus.Failed -> stringResource(Res.string.karaoke_failed)
                    karaokeStatus == KaraokeStatus.Preparing -> if (pct > 0) "Preparing · $pct%" else stringResource(Res.string.karaoke_preparing)
                    pct >= 100 -> "Separated · 100%"
                    else -> "Separating · $pct%"
                }
                val toggleKaraoke: (Boolean) -> Unit = { next ->
                    onTouch()
                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                    if (next) {
                        AutomixModels.install(context)
                        if (karaokeEngineMode == 1 && !AutomixModels.isRoformerModelReady) {
                            AutomixModels.downloadRoformer()
                        } else if (karaokeEngineMode != 1 && !AutomixModels.isKaraokeModelReady) {
                            AutomixModels.downloadKaraoke()
                        }
                    }
                    settings.setKaraokeEnabled(next)
                }
                IosMenuRow(
                    label = "Karaoke",
                    description = karaokeSubtitle,
                    icon = Icons.Rounded.MicExternalOn,
                    enabled = !karaokeUnsupported,
                    onClick = { toggleKaraoke(!karaokeOn) },
                    trailing = {
                        GlasmioSwitch(
                            checked = karaokeOn,
                            onCheckedChange = toggleKaraoke,
                            enabled = !karaokeUnsupported,
                            backdrop = controlBackdrop,
                        )
                    },
                )

                AnimatedVisibility(
                    visible = karaokeOn && !karaokeUnsupported,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(top = 4.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(
                            KaraokeStem.Vocals,
                            KaraokeStem.Drums,
                            KaraokeStem.Bass,
                            KaraokeStem.Other,
                        ).forEach { stem ->
                            GlasmioKaraokeStemRow(
                                stem = stem,
                                value = karaokeMix[stem],
                                active = karaokeOn,
                                backdrop = controlBackdrop,
                                onValueChange = { v ->
                                    onTouch()
                                    settings.setKaraokeLevel(stem, v)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1:1 Glasmio Liquid Glass bottom sheet for YouTube Comments opened from the player 3-dot menu.
 */
@Composable
fun GlasmioYouTubeCommentsSheet(
    videoId: String,
    songTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp * 0.78f).dp
    val sheetBackdrop = LocalPlayerGlasmioBackdrop.current
        ?: LocalBlurBackdrop.current
        ?: emptyBackdrop()
    val darkGlassColors = remember { defaultGlassColors(isDark = true) }
    val sheetState = io.github.neoruaa.glasmio.ui.rememberGlasmioSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var comments by remember(videoId) { mutableStateOf<List<com.music.storm.data.YouTubeComment>>(emptyList()) }
    var nextPage by remember(videoId) { mutableStateOf<org.schabi.newpipe.extractor.Page?>(null) }
    var loading by remember(videoId) { mutableStateOf(true) }
    var loadingMore by remember(videoId) { mutableStateOf(false) }
    var disabled by remember(videoId) { mutableStateOf(false) }
    var errorMsg by remember(videoId) { mutableStateOf<String?>(null) }

    LaunchedEffect(videoId) {
        loading = true
        errorMsg = null
        disabled = false
        runCatching { com.music.storm.data.YouTubeCommentsRepository.fetchInitial(videoId) }
            .onSuccess { page ->
                comments = page.comments
                nextPage = page.nextPage
                disabled = page.commentsDisabled
            }
            .onFailure { err ->
                errorMsg = err.message ?: "Could not load comments"
            }
        loading = false
    }

    CompositionLocalProvider(LocalGlassColors provides darkGlassColors) {
        GlasmioBottomSheet(
            onDismissRequest = onDismiss,
            modifier = modifier,
            sheetState = sheetState,
            skipPartiallyExpanded = true,
            backdrop = sheetBackdrop,
            visible = true,
            fitContent = true,
            alwaysGlass = true,
            title = "Comments",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Comments",
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = songTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { scope.launch { sheetState.hide() } }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }

                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    disabled -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Comments are turned off for this track.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                        }
                    }

                    errorMsg != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = errorMsg ?: "Unable to load comments",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFF8A80),
                            )
                        }
                    }

                    comments.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No comments yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                        }
                    }

                    else -> {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(comments.size, key = { idx -> "${comments[idx].id}_$idx" }) { idx ->
                                val c = comments[idx]
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SheetGroupShape)
                                        .background(SheetCellBg)
                                        .border(0.75.dp, SheetCellBorder, SheetGroupShape)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (!c.avatarUrl.isNullOrBlank()) {
                                            coil3.compose.AsyncImage(
                                                model = c.avatarUrl,
                                                contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape),
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = c.author,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (c.publishedTime.isNotBlank()) {
                                                Text(
                                                    text = c.publishedTime,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.54f),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        if (c.isPinned) {
                                            Text(
                                                text = "Pinned",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF64D2FF),
                                            )
                                        }
                                    }
                                    if (c.text.isNotBlank()) {
                                        Text(
                                            text = c.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.90f),
                                        )
                                    }
                                    if (c.likeCount.isNotBlank() || c.replyCount > 0 || c.isHearted) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (c.likeCount.isNotBlank()) {
                                                Text(
                                                    text = "👍 ${c.likeCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.62f),
                                                )
                                            }
                                            if (c.replyCount > 0) {
                                                Text(
                                                    text = "${c.replyCount} replies",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.62f),
                                                )
                                            }
                                            if (c.isHearted) {
                                                Text(
                                                    text = "♥ Creator",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFFF6961),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (nextPage != null) {
                                item(key = "load_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .clickable(enabled = !loadingMore) {
                                                val pageToLoad = nextPage ?: return@clickable
                                                loadingMore = true
                                                scope.launch {
                                                    runCatching {
                                                        com.music.storm.data.YouTubeCommentsRepository.fetchMore(videoId, pageToLoad)
                                                    }.onSuccess { more ->
                                                        comments = comments + more.comments
                                                        nextPage = more.nextPage
                                                    }
                                                    loadingMore = false
                                                }
                                            }
                                            .padding(vertical = 11.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (loadingMore) "Loading…" else "Load more comments",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                            item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}
