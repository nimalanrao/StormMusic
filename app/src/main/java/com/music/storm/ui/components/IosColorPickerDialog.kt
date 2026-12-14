package com.music.storm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.ui.icons.SfIcons
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlin.math.abs

private object IosColorMath {
    fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r, g, b) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r + m, g + m, b + m)
    }

    fun colorToHsv(color: Color): Triple<Float, Float, Float> {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val hue = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }.let { ((it % 360f) + 360f) % 360f }
        val saturation = if (max == 0f) 0f else delta / max
        return Triple(hue, saturation, max)
    }

    fun colorToHex(color: Color): String = "%06X".format(color.toArgb() and 0xFFFFFF)

    fun parseHexColor(hex: String): Color? {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        val rgb = cleaned.toIntOrNull(16) ?: return null
        return Color(0xFF000000.toInt() or rgb)
    }
}

private val GlasmioSwatchShape = ContinuousRoundedRectangle(16.dp)

/** Exact 10×12 iOS palette from Glasmio's IosColorPicker.kt. */
private val GlasmioIosColorGrid: List<List<Color>> = listOf(
    listOf(0xFFFEFFFE, 0xFFEBEBEB, 0xFFD6D6D6, 0xFFC2C2C2, 0xFFADADAD, 0xFF999999, 0xFF858585, 0xFF707070, 0xFF5C5C5C, 0xFF474747, 0xFF333333, 0xFF000000),
    listOf(0xFF00374A, 0xFF011D57, 0xFF11053B, 0xFF2E063D, 0xFF3C071B, 0xFF5C0701, 0xFF5A1C00, 0xFF583300, 0xFF563D00, 0xFF666100, 0xFF4F5504, 0xFF263E0F),
    listOf(0xFF004D65, 0xFF012F7B, 0xFF1A0A52, 0xFF450D59, 0xFF551029, 0xFF831100, 0xFF7B2900, 0xFF7A4A00, 0xFF785800, 0xFF8D8602, 0xFF6F760A, 0xFF38571A),
    listOf(0xFF016E8F, 0xFF0042A9, 0xFF2C0977, 0xFF61187C, 0xFF791A3D, 0xFFB51A00, 0xFFAD3E00, 0xFFA96800, 0xFFA67B01, 0xFFC4BC00, 0xFF9BA50E, 0xFF4E7A27),
    listOf(0xFF008CB4, 0xFF0056D6, 0xFF371A94, 0xFF7A219E, 0xFF99244F, 0xFFE22400, 0xFFDA5100, 0xFFD38301, 0xFFD19D01, 0xFFF5EC00, 0xFFC3D117, 0xFF669D34),
    listOf(0xFF00A1D8, 0xFF0061FD, 0xFF4D22B2, 0xFF982ABC, 0xFFB92D5D, 0xFFFF4015, 0xFFFF6A00, 0xFFFFAB01, 0xFFFCC700, 0xFFFEFB41, 0xFFD9EC37, 0xFF76BB40),
    listOf(0xFF01C7FC, 0xFF3A87FD, 0xFF5E30EB, 0xFFBE38F3, 0xFFE63B7A, 0xFFFE6250, 0xFFFE8648, 0xFFFEB43F, 0xFFFECB3E, 0xFFFFF76B, 0xFFE4EF65, 0xFF96D35F),
    listOf(0xFF52D6FC, 0xFF74A7FF, 0xFF864FFD, 0xFFD357FE, 0xFFEE719E, 0xFFFF8C82, 0xFFFEA57D, 0xFFFEC777, 0xFFFED977, 0xFFFFF994, 0xFFEAF28F, 0xFFB1DD8B),
    listOf(0xFF93E3FC, 0xFFA7C6FF, 0xFFB18CFE, 0xFFE292FE, 0xFFF4A4C0, 0xFFFFB5AF, 0xFFFFC5AB, 0xFFFED9A8, 0xFFFDE4A8, 0xFFFFFBB9, 0xFFF1F7B7, 0xFFCDE8B5),
    listOf(0xFFCBF0FF, 0xFFD2E2FE, 0xFFD8C9FE, 0xFFEFCAFE, 0xFFF9D3E0, 0xFFFFDAD8, 0xFFFFE2D6, 0xFFFEECD4, 0xFFFEF1D5, 0xFFFDFBDD, 0xFFF6FADB, 0xFFDEEED4),
).map { row -> row.map(::Color) }

/** Quick-access iOS color dots matching Glasmio's IosColorPicker.kt. */
private val GlasmioQuickColors: List<Color> = listOf(
    0xFF34C759, 0xFFFFCC00, 0xFFFF8D28, 0xFFFF383C, 0xFFCB30E0,
    0xFF0088FF, 0xFF6155F5, 0xFFFF2D55, 0xFFAC7F5E,
).map(::Color)

private enum class IosPickerTab(val label: String) {
    GRID("Grid"),
    SPECTRUM("Spectrum"),
    SLIDERS("Sliders"),
}

/**
 * Glasmio-styled iOS Color Picker sheet (Grid | Spectrum | Sliders),
 * modeled directly on Glasmio's `IosColorPicker`: 10×12 seamless Apple swatch grid,
 * interactive HSB Spectrum, GlasmioSlider RGB channels, 72dp split-diagonal preview
 * squircle, iOS circular quick-color dots, and #HEX input.
 */
@Composable
fun IosColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onReset: (() -> Unit)? = null,
    resetLabel: String = "Adaptive",
) {
    val initialHsv = remember(initialColor) { IosColorMath.colorToHsv(initialColor) }
    var hue by rememberSaveable(initialColor) { mutableFloatStateOf(initialHsv.first) }
    var saturation by rememberSaveable(initialColor) { mutableFloatStateOf(initialHsv.second) }
    var value by rememberSaveable(initialColor) { mutableFloatStateOf(initialHsv.third) }
    var selectedTab by rememberSaveable(initialColor) { mutableStateOf(IosPickerTab.GRID) }

    val selectedColor = IosColorMath.hsvToColor(hue, saturation, value)
    var hexInput by rememberSaveable(initialColor) {
        mutableStateOf(IosColorMath.colorToHex(initialColor))
    }

    fun selectColor(color: Color) {
        val (h, s, v) = IosColorMath.colorToHsv(color)
        hue = h
        saturation = s
        value = v
        hexInput = IosColorMath.colorToHex(color)
    }

    fun syncHex() {
        hexInput = IosColorMath.colorToHex(IosColorMath.hsvToColor(hue, saturation, value))
    }

    val glassColors = LocalGlassColors.current
    val surfaceColor = if (glassColors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val elevatedBg = if (glassColors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val separatorColor = glassColors.separator
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    val tabItems = remember { IosPickerTab.entries.mapIndexed { i, t -> i to t.label } }
    val sheetShape = remember { ContinuousRoundedRectangle(32.dp) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(surfaceColor)
                    .border(
                        0.75.dp,
                        if (glassColors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                        sheetShape,
                    )
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                // Glasmio-style Sheet Top Toolbar: circular X close | centered title | Apply check
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(elevatedBg)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SfIcons.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { onConfirm(selectedColor.toArgb()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SfIcons.Check,
                            contentDescription = "Apply",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                GlasmioSegmentedControl(
                    items = tabItems,
                    selected = selectedTab.ordinal,
                    onSelected = { idx -> selectedTab = IosPickerTab.entries[idx] },
                    backdrop = sliderBackdrop,
                    height = 36.dp,
                    modifier = Modifier.fillMaxWidth(),
                    itemContent = { idx, isSelected ->
                        Text(
                            text = IosPickerTab.entries[idx].label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                Spacer(Modifier.height(16.dp))

                // Stable picker viewport matching Glasmio's IosColorPicker across all 3 modes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                ) {
                    when (selectedTab) {
                        IosPickerTab.GRID -> GlasmioColorGrid(selectedColor) { selectColor(it) }
                        IosPickerTab.SPECTRUM -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            IosSaturationValuePanel(
                                hue = hue,
                                saturation = saturation,
                                value = value,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) { s, v ->
                                saturation = s
                                value = v
                                syncHex()
                            }
                            IosHueSlider(hue) { h ->
                                hue = h
                                syncHex()
                            }
                        }
                        IosPickerTab.SLIDERS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            IosChannelGlasmioSlider("Red", selectedColor.red, sliderBackdrop) {
                                selectColor(selectedColor.copy(red = it))
                            }
                            IosChannelGlasmioSlider("Green", selectedColor.green, sliderBackdrop) {
                                selectColor(selectedColor.copy(green = it))
                            }
                            IosChannelGlasmioSlider("Blue", selectedColor.blue, sliderBackdrop) {
                                selectColor(selectedColor.copy(blue = it))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // #HEX input pill + optional reset pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Capsule())
                            .background(elevatedBg)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        BasicTextField(
                            value = hexInput,
                            onValueChange = { input ->
                                val clean = input.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                                hexInput = clean
                                IosColorMath.parseHexColor(clean)?.let { parsed ->
                                    val (h, s, v) = IosColorMath.colorToHsv(parsed)
                                    hue = h
                                    saturation = s
                                    value = v
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (onReset != null) {
                        Box(
                            modifier = Modifier
                                .clip(Capsule())
                                .background(elevatedBg)
                                .clickable(onClick = onReset)
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = resetLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(separatorColor),
                )
                Spacer(Modifier.height(16.dp))

                // Glasmio bottom dock: 72dp split-diagonal preview squircle + 2 rows of iOS quick dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(GlasmioSwatchShape)
                            .drawWithCache {
                                val upperLeft = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                onDrawBehind {
                                    drawRect(Color.White)
                                    drawPath(upperLeft, Color.Black)
                                    drawRect(selectedColor)
                                }
                            }
                            .border(
                                0.75.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                GlasmioSwatchShape,
                            ),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlasmioQuickColors.chunked(5).forEachIndexed { rowIndex, swatches ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                swatches.forEach { swatch ->
                                    GlasmioQuickColorDot(
                                        swatch = swatch,
                                        selectedColor = selectedColor,
                                        onSelected = { selectColor(it) },
                                    )
                                }
                                if (rowIndex == 1) {
                                    // Match Glasmio's 5-column symmetry with Apply pill dot
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(elevatedBg)
                                            .clickable { onConfirm(selectedColor.toArgb()) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = SfIcons.Check,
                                            contentDescription = "Apply",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(14.dp),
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
}

@Composable
private fun GlasmioColorGrid(selectedColor: Color, onPick: (Color) -> Unit) {
    val selectedArgb = selectedColor.copy(alpha = 1f).toArgb()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(GlasmioSwatchShape),
    ) {
        GlasmioIosColorGrid.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                row.forEach { swatch ->
                    val isSelected = swatch.toArgb() == selectedArgb
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(swatch)
                            .clickable { onPick(swatch) },
                    ) {
                        if (isSelected) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .border(2.5.dp, Color.White),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlasmioQuickColorDot(
    swatch: Color,
    selectedColor: Color,
    onSelected: (Color) -> Unit,
) {
    val selected = swatch.toArgb() == selectedColor.copy(alpha = 1f).toArgb()
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(swatch)
            .clickable { onSelected(swatch) },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(22.dp)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

@Composable
private fun IosChannelGlasmioSlider(
    label: String,
    channel: Float,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = (channel * 255f).toInt().toString(),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        GlasmioSlider(
            value = channel.coerceIn(0f, 1f),
            onValueChange = onChange,
            valueRange = 0f..1f,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun IosSaturationValuePanel(
    hue: Float,
    saturation: Float,
    value: Float,
    modifier: Modifier = Modifier,
    onChange: (Float, Float) -> Unit,
) {
    val hueColor = IosColorMath.hsvToColor(hue, 1f, 1f)
    Box(
        modifier = modifier
            .clip(GlasmioSwatchShape)
            .pointerInput(hue) {
                detectTapGestures { offset ->
                    onChange(
                        (offset.x / size.width).coerceIn(0f, 1f),
                        1f - (offset.y / size.height).coerceIn(0f, 1f),
                    )
                }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onChange(
                        (change.position.x / size.width).coerceIn(0f, 1f),
                        1f - (change.position.y / size.height).coerceIn(0f, 1f),
                    )
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val thumb = Offset(saturation * size.width, (1f - value) * size.height)
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 10.dp.toPx(), center = thumb)
            drawCircle(Color.White, radius = 8.dp.toPx(), center = thumb)
            drawCircle(IosColorMath.hsvToColor(hue, saturation, value), radius = 5.5.dp.toPx(), center = thumb)
        }
    }
}

@Composable
private fun IosHueSlider(
    hue: Float,
    onChange: (Float) -> Unit,
) {
    val hueColors = remember {
        List(7) { i -> IosColorMath.hsvToColor(i * 60f, 1f, 1f) }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(Capsule())
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onChange((offset.x / size.width).coerceIn(0f, 1f) * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onChange((change.position.x / size.width).coerceIn(0f, 1f) * 360f)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(hueColors))
            val thumb = Offset((hue / 360f) * size.width, size.height / 2f)
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 11.dp.toPx(), center = thumb)
            drawCircle(Color.White, radius = 9.dp.toPx(), center = thumb)
            drawCircle(IosColorMath.hsvToColor(hue, 1f, 1f), radius = 6.dp.toPx(), center = thumb)
        }
    }
}
