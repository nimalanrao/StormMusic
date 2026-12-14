package com.music.storm.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.music.storm.data.fonts.FontCategory
import com.music.storm.data.fonts.InstalledFont
import com.music.storm.data.fonts.MarketplaceFont
import com.music.storm.data.fonts.StormFontRepository
import com.music.storm.data.settings.AppFont
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.theme.SFProDisplay
import com.music.storm.ui.theme.SFProDisplayLegacy
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val FILTER_LABELS = listOf("All", "Mono", "Pixel", "Sans")

@Composable
fun StormFontScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        StormFontRepository.init(context)
    }

    val installedFonts by StormFontRepository.installedFonts.collectAsStateWithLifecycle()
    val activeFontId by StormFontRepository.activeFontId.collectAsStateWithLifecycle()
    val activeFontName by StormFontRepository.activeFontName.collectAsStateWithLifecycle()
    val activeFontFamily by StormFontRepository.activeFontFamily.collectAsStateWithLifecycle()
    val downloadingIds by StormFontRepository.downloadingIds.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val letterSpacing by AppSettings.fontLetterSpacing.collectAsStateWithLifecycle()
    val fontSizeScale by AppSettings.fontSizeScale.collectAsStateWithLifecycle()
    val fontWeightOffset by AppSettings.fontWeightOffset.collectAsStateWithLifecycle()

    var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val installedById = remember(installedFonts) { installedFonts.associateBy { it.id } }
    val yourFonts = remember(installedFonts) {
        installedFonts.sortedByDescending { it.installedAt }
    }

    val previewFamily: FontFamily = activeFontFamily ?: when (appFont) {
        AppFont.LEGACY -> SFProDisplayLegacy
        AppFont.DEFAULT -> SFProDisplay
    }
    val previewLabel: String = activeFontName ?: when (appFont) {
        AppFont.LEGACY -> "SF Pro Display Legacy"
        AppFont.DEFAULT -> "SF Pro Display"
    }

    val filteredCatalog = remember(selectedFilter) {
        when (selectedFilter) {
            1 -> StormFontRepository.marketplaceCatalog.filter { it.category == FontCategory.MONOSPACE }
            2 -> StormFontRepository.marketplaceCatalog.filter { it.category == FontCategory.PIXEL_RETRO }
            3 -> StormFontRepository.marketplaceCatalog.filter {
                it.category == FontCategory.SANS_CLEAN || it.category == FontCategory.SERIF_CLASSIC
            }
            else -> StormFontRepository.marketplaceCatalog
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                statusMessage = null
                val result = StormFontRepository.importCustomFont(context, uri)
                result.onSuccess { imported ->
                    StormFontRepository.selectFont(imported.id, imported.name, imported.path)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    statusMessage = "Imported ${imported.name}"
                }.onFailure { err ->
                    statusMessage = err.message ?: "Could not import font file"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 32.dp,
            ),
    ) {
        SettingsPageTitle("Storm Font")

        // Live Preview Card
        FontLivePreviewCard(
            activeName = previewLabel,
            fontFamily = previewFamily,
            letterSpacingSp = letterSpacing,
            sizeScale = fontSizeScale,
            weightOffset = fontWeightOffset,
        )

        // Font Customization (Character Spacing, Size, Weight)
        val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
        val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceBg) }
        val isCustomized = letterSpacing != 0f || fontSizeScale != 1f || fontWeightOffset != 0
        SettingsGroup(
            header = "Customize Font",
            footer = "Adjust character spacing, text size, and weight across the app.",
            topSpacing = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Letter Spacing",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (letterSpacing == 0f) "Default" else "%+.1f sp".format(letterSpacing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                GlasmioSlider(
                    value = letterSpacing,
                    onValueChange = { AppSettings.setFontLetterSpacing((it * 10f).roundToInt() / 10f) },
                    valueRange = -1.5f..3.0f,
                    backdrop = sliderBackdrop,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            RowDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Text Size",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${(fontSizeScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                GlasmioSlider(
                    value = fontSizeScale,
                    onValueChange = { AppSettings.setFontSizeScale((it * 20f).roundToInt() / 20f) },
                    valueRange = 0.85f..1.20f,
                    backdrop = sliderBackdrop,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            RowDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
            ) {
                Text(
                    text = "Font Weight",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                SegmentedControl(
                    options = listOf("Light", "Normal", "Medium", "Bold"),
                    selectedIndex = (fontWeightOffset + 1).coerceIn(0, 3),
                    onSelect = { idx -> AppSettings.setFontWeightOffset(idx - 1) },
                )
            }
            if (isCustomized) {
                RowDivider()
                DestructiveRow(
                    label = "Reset Font Style",
                    onClick = { AppSettings.resetFontCustomization() },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Import Custom Font Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(ContinuousRoundedRectangle(14.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable {
                    importLauncher.launch(
                        arrayOf(
                            "font/ttf",
                            "font/otf",
                            "application/x-font-ttf",
                            "application/x-font-otf",
                        ),
                    )
                }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Import Custom Font (.ttf / .otf)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }

        if (statusMessage != null) {
            Text(
                text = statusMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp),
            )
        }

        // Your Fonts section (Built-in + Downloaded & Imported Fonts)
        SettingsGroup(
            header = "Your Fonts",
            footer = "Built-in SF Pro Display plus every font downloaded from the marketplace or imported as .ttf / .otf.",
        ) {
            BuiltInFontRow(
                title = "SF Pro Display",
                subtitle = "Default · Apple Music optical weights",
                fontFamily = SFProDisplay,
                selected = activeFontId == null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    StormFontRepository.clearCustomFont()
                    AppSettings.setAppFont(AppFont.DEFAULT)
                },
            )

            yourFonts.forEach { font ->
                RowDivider()
                ImportedFontRow(
                    font = font,
                    selected = activeFontId == font.id,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        StormFontRepository.selectFont(font.id, font.name, font.path)
                    },
                    onDelete = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        StormFontRepository.deleteFont(context, font.id)
                    },
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Marketplace Filter Segmented Control
        MarketplaceFilterBar(
            selectedIndex = selectedFilter,
            onSelect = { selectedFilter = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        // Storm Font Marketplace
        SettingsGroup(
            header = "Storm Font Marketplace",
            footer = "Curated Monocraft and Nerd Fonts downloaded directly to Storm's local storage.",
        ) {
            filteredCatalog.forEachIndexed { index, font ->
                if (index > 0) RowDivider()
                val installed = installedById[font.id]
                val isDownloading = font.id in downloadingIds
                val isActive = activeFontId == font.id

                MarketplaceFontRow(
                    font = font,
                    installed = installed,
                    isDownloading = isDownloading,
                    isActive = isActive,
                    onDownload = {
                        scope.launch {
                            statusMessage = null
                            val result = StormFontRepository.downloadMarketplaceFont(context, font)
                            result.onSuccess { dl ->
                                StormFontRepository.selectFont(dl.id, dl.name, dl.path)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                statusMessage = "${dl.name} added to Your Fonts"
                            }.onFailure { err ->
                                statusMessage = "Failed to download ${font.name}: ${err.message ?: "Network error"}"
                            }
                        }
                    },
                    onApply = {
                        if (installed != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            StormFontRepository.selectFont(installed.id, installed.name, installed.path)
                        }
                    },
                    onDelete = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        StormFontRepository.deleteFont(context, font.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun FontLivePreviewCard(
    activeName: String,
    fontFamily: FontFamily,
    letterSpacingSp: Float = 0f,
    sizeScale: Float = 1f,
    weightOffset: Int = 0,
) {
    val headingWeight = FontWeight((600 + weightOffset * 100).coerceIn(200, 900))
    val bodyWeight = FontWeight((400 + weightOffset * 100).coerceIn(200, 900))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(ContinuousRoundedRectangle(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LIVE PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = activeName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Storm Music — The quick brown fox 0123",
            fontFamily = fontFamily,
            fontWeight = headingWeight,
            fontSize = (20f * sizeScale).sp,
            lineHeight = (26f * sizeScale).sp,
            letterSpacing = letterSpacingSp.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "ABCDEFGHIJKLMNOPQRSTUVWXYZ · 0123456789",
            fontFamily = fontFamily,
            fontWeight = bodyWeight,
            fontSize = (12f * sizeScale).sp,
            letterSpacing = letterSpacingSp.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MarketplaceFilterBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val glassColors = LocalGlassColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val cellBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    val items = remember { FILTER_LABELS.mapIndexed { idx, label -> idx to label } }

    GlasmioSegmentedControl(
        items = items,
        selected = selectedIndex,
        onSelected = { index ->
            if (index != selectedIndex) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(index)
            }
        },
        modifier = modifier.fillMaxWidth(),
        backdrop = cellBackdrop,
        height = 38.dp,
        itemContent = { index, isSelected ->
            val label = FILTER_LABELS.getOrElse(index) { "" }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.W700 else FontWeight.W500,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun BuiltInFontRow(
    title: String,
    subtitle: String,
    fontFamily: FontFamily,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = fontFamily,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Spacer(Modifier.width(12.dp))
            ActiveCheckBadge()
        }
    }
}

@Composable
private fun ImportedFontRow(
    font: InstalledFont,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val previewFamily = remember(font.path) { StormFontRepository.loadFontFamily(font.path) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(start = 16.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = font.name,
                fontFamily = previewFamily ?: MaterialTheme.typography.titleMedium.fontFamily,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = font.source,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            ActiveCheckBadge()
            Spacer(Modifier.width(4.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete ${font.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MarketplaceFontRow(
    font: MarketplaceFont,
    installed: InstalledFont?,
    isDownloading: Boolean,
    isActive: Boolean,
    onDownload: () -> Unit,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    val previewFamily = remember(installed?.path) {
        installed?.let { StormFontRepository.loadFontFamily(it.path) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isDownloading) {
                if (installed != null) onApply() else onDownload()
            }
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = font.name,
                    fontFamily = previewFamily ?: MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.W600,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                SourceBadge(text = font.source)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${font.category.label} · ${font.subtitle}",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(10.dp))

        when {
            isDownloading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            isActive -> {
                ActiveCheckBadge()
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${font.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            installed != null -> {
                Box(
                    modifier = Modifier
                        .clip(ContinuousRoundedRectangle(10.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onApply)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Apply",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${font.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .clip(ContinuousRoundedRectangle(10.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        .clickable(onClick = onDownload)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download ${font.name}",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Get",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(ContinuousRoundedRectangle(6.dp))
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ActiveCheckBadge() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Active",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(14.dp),
        )
    }
}
