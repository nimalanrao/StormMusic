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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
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

private const val GridColumns = 12

private val IosGridColors: List<Color> = buildList {
    repeat(GridColumns) { i ->
        val level = 1f - i / (GridColumns - 1f)
        add(Color(level, level, level))
    }
    val bands = listOf(0.45f to 1f, 0.65f to 1f, 0.85f to 1f, 1f to 0.7f, 1f to 0.35f)
    bands.forEach { (v, sat) ->
        repeat(GridColumns) { i ->
            add(IosColorMath.hsvToColor(i * 360f / GridColumns, sat, v))
        }
    }
}

private enum class IosPickerTab(val label: String) {
    GRID("Grid"),
    SPECTRUM("Spectrum"),
    SLIDERS("Sliders"),
}

/**
 * Native iOS / Glasmio-styled 3-tab Color Picker (Grid | Spectrum | Sliders)
 * with GlasmioSegmentedControl, GlasmioSlider RGB channels, HSB touch spectrum, and #HEX input.
 */
@Composable
fun IosColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onReset: (() -> Unit)? = null,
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

    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    val tabItems = remember { IosPickerTab.entries.mapIndexed { i, t -> i to t.label } }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(ContinuousRoundedRectangle(28.dp))
                .background(surfaceColor)
                .border(
                    0.75.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    ContinuousRoundedRectangle(28.dp),
                )
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(Capsule())
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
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

            Spacer(Modifier.height(18.dp))

            when (selectedTab) {
                IosPickerTab.GRID -> IosColorGrid(selectedColor) { selectColor(it) }
                IosPickerTab.SPECTRUM -> {
                    IosSaturationValuePanel(hue, saturation, value) { s, v ->
                        saturation = s
                        value = v
                        syncHex()
                    }
                    Spacer(Modifier.height(14.dp))
                    IosHueSlider(hue) { h ->
                        hue = h
                        syncHex()
                    }
                }
                IosPickerTab.SLIDERS -> {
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

            Spacer(Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(selectedColor)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape),
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(ContinuousRoundedRectangle(12.dp))
                        .background(surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onReset != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Capsule())
                            .background(surfaceVariant)
                            .clickable(onClick = onReset)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Adaptive",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(Capsule())
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onConfirm(selectedColor.toArgb()) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Apply",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun IosColorGrid(selectedColor: Color, onPick: (Color) -> Unit) {
    val selectedArgb = selectedColor.toArgb()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IosGridColors.chunked(GridColumns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { swatch ->
                    val isSelected = swatch.toArgb() == selectedArgb
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.14f), CircleShape)
                                },
                            )
                            .clickable { onPick(swatch) },
                    )
                }
            }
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
    Column(modifier = Modifier.padding(bottom = 6.dp)) {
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
    onChange: (Float, Float) -> Unit,
) {
    val hueColor = IosColorMath.hsvToColor(hue, 1f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(14.dp))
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
            .height(24.dp)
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
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 10.dp.toPx(), center = thumb)
            drawCircle(Color.White, radius = 8.dp.toPx(), center = thumb)
            drawCircle(IosColorMath.hsvToColor(hue, 1f, 1f), radius = 5.5.dp.toPx(), center = thumb)
        }
    }
}
