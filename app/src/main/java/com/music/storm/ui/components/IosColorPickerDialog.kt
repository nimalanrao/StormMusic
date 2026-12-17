package com.music.storm.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Clean bottom-anchored Spectrum-only iOS Color Picker sheet:
 * slides up from the bottom edge with interactive HSB spectrum, hue bar,
 * live preview swatch, #HEX entry, and optional Adaptive reset.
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

    val selectedColor = IosColorMath.hsvToColor(hue, saturation, value)
    var hexInput by rememberSaveable(initialColor) {
        mutableStateOf(IosColorMath.colorToHex(initialColor))
    }

    fun syncHex() {
        hexInput = IosColorMath.colorToHex(IosColorMath.hsvToColor(hue, saturation, value))
    }

    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 420f))
    }

    val glassColors = LocalGlassColors.current
    val surfaceColor = if (glassColors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val elevatedBg = if (glassColors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f * reveal.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = reveal.value
                        translationY = (1f - p) * 280.dp.toPx()
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .clip(sheetShape)
                    .background(surfaceColor)
                    .border(
                        0.75.dp,
                        if (glassColors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                        sheetShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                // Sheet grab handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(Capsule())
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)),
                )

                // Top toolbar: X close | centered title | Apply button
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
                            .clip(Capsule())
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { onConfirm(selectedColor.toArgb()) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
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

                Spacer(Modifier.height(16.dp))

                // Spectrum-only HSB picker + Hue bar
                IosSaturationValuePanel(
                    hue = hue,
                    saturation = saturation,
                    value = value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) { s, v ->
                    saturation = s
                    value = v
                    syncHex()
                }

                Spacer(Modifier.height(14.dp))

                IosHueSlider(hue) { h ->
                    hue = h
                    syncHex()
                }

                Spacer(Modifier.height(16.dp))

                // Live preview swatch + #HEX input + optional Adaptive reset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(selectedColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape),
                    )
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
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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
                Spacer(Modifier.height(6.dp))
            }
        }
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
    val shape = remember { ContinuousRoundedRectangle(18.dp) }
    Box(
        modifier = modifier
            .clip(shape)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), shape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val cx = (saturation.coerceIn(0f, 1f) * size.width)
            val cy = ((1f - value.coerceIn(0f, 1f)) * size.height)
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = 12.dp.toPx(),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = IosColorMath.hsvToColor(hue, saturation, value),
                radius = 7.dp.toPx(),
                center = Offset(cx, cy),
            )
        }
    }
}

@Composable
private fun IosHueSlider(
    hue: Float,
    onChange: (Float) -> Unit,
) {
    val rainbow = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(Capsule())
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), Capsule())
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    onChange(((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onChange(((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(rainbow))
            val x = ((hue.coerceIn(0f, 360f) / 360f) * size.width).coerceIn(12.dp.toPx(), size.width - 12.dp.toPx())
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = 12.dp.toPx(),
                center = Offset(x, size.height / 2f),
            )
            drawCircle(
                color = Color.White,
                radius = 10.5.dp.toPx(),
                center = Offset(x, size.height / 2f),
            )
            drawCircle(
                color = IosColorMath.hsvToColor(hue, 1f, 1f),
                radius = 7.5.dp.toPx(),
                center = Offset(x, size.height / 2f),
            )
        }
    }
}
