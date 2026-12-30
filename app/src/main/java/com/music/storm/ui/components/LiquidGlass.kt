/*
 * Unified Liquid Glass integration supporting all four Storm visual modes:
 *   - LOW_END: crisp solid surfaces, zero dynamic blur or refraction
 *   - LEGACY: classic Kyant0/backdrop Liquid Glass (with Performance & Ultra Smooth presets)
 *   - GLASMIO: Glasmio native iOS Liquid Glass
 *   - AUREN: 1:1 Auden Liquid Glass (UiUi/IPR AGSL GlassMaterial + Prism spectral option + GlassFlex)
 */
package com.music.storm.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.ui.components.backdrop.Backdrop
import com.music.storm.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.storm.ui.components.backdrop.backdrops.emptyBackdrop
import com.music.storm.ui.components.backdrop.drawBackdrop
import com.music.storm.ui.components.backdrop.effects.blur
import com.music.storm.ui.components.backdrop.effects.colorControls
import com.music.storm.ui.components.backdrop.effects.lens
import com.music.storm.ui.components.backdrop.highlight.Highlight
import com.music.storm.ui.components.backdrop.highlight.HighlightElement
import com.music.storm.ui.components.backdrop.highlight.HighlightStyle
import com.music.storm.ui.components.backdrop.internal.ShapeProvider
import com.music.storm.ui.components.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/** Whether any Liquid Glass mode (Legacy, Glasmio, or Auren) is active. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/** Backdrop blur pipeline requires Android 12 (API 31). */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/** Warms up Liquid Glass AGSL shader engines on a background thread during startup. */
fun preloadLiquidGlassEngine() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { SharedLiquidMenuShaders.programs }
        runCatching {
            android.graphics.RuntimeShader(
                com.music.storm.ui.components.backdrop.internal.RoundedRectRefractionShaderString,
            )
            android.graphics.RuntimeShader(
                com.music.storm.ui.components.backdrop.internal.DefaultHighlightShaderString,
            )
        }
    }
}

/** Legacy Liquid Glass defaults. */
private const val VIBRANCY = 2.0f
private const val BLUR_RADIUS_DP = 6.0f
private const val LENS_HEIGHT = 0.60f
private const val LENS_AMOUNT = 0.69f
private const val LENS_MAX_DP = 48f
private const val DARK_SURFACE_OPACITY = 0.50f
private const val LIGHT_SURFACE_OPACITY = 0.40f
private const val SURFACE_OPACITY = DARK_SURFACE_OPACITY
private const val GLASS_RESOLUTION_SCALE = 0.33f
private const val FROST_BLUR_RADIUS_DP = 14f
private const val FROST_RESOLUTION_SCALE = 0.20f
private const val ULTRA_SMOOTH_BLUR_RADIUS_DP = 10f
private const val ULTRA_SMOOTH_RESOLUTION_SCALE = 0.14f
private const val ULTRA_SMOOTH_SURFACE_OPACITY = 0.22f

/** Auden glass tuning constants. */
internal const val GLASS_DESIGN_POINT = 0.6f
internal fun slider(opacity: Float) = (opacity / 1.5f).coerceIn(0f, 1f)
internal fun glassRefractionScale(opacity: Float): Float {
    val p = slider(opacity)
    return if (p <= GLASS_DESIGN_POINT) 1f + 0.2f * (GLASS_DESIGN_POINT - p) / GLASS_DESIGN_POINT
    else 1f - 0.6f * (p - GLASS_DESIGN_POINT) / (1f - GLASS_DESIGN_POINT)
}

internal val GLASS_EDGE_WIDTH = 0.45.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.08f)

internal val DARK_FILM = Color(0xFF454549).copy(alpha = 0.68f)
internal val LIGHT_FILM = Color(0xFFFFFFFF).copy(alpha = 0.66f)
internal const val ALERT_FILM_GAIN = 1.28f

val NAV_GLASS_RIM = Highlight(
    width = 0.45.dp,
    blurRadius = 0.2.dp,
    style = HighlightStyle.Default(
        color = Color.White.copy(alpha = 0.18f),
        angle = 90f,
        falloff = 2.8f,
    ),
    sides = Highlight(
        width = 0.45.dp,
        blurRadius = 0.2.dp,
        style = HighlightStyle.Default(
            color = Color.Black.copy(alpha = 0.27f),
            blendMode = BlendMode.SrcOver,
            angle = 0f,
            falloff = 1.7f,
        ),
    ),
)

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

@Composable
fun glassIndicatorColor(): Color {
    val mode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return if (mode == LiquidGlassMode.AUREN) {
        if (light) Color.Black.copy(alpha = 0.08f) else Color(0xFF0E0E10).copy(alpha = 0.42f)
    } else {
        if (light) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)
    }
}

@Composable
fun navGlassTint(
    dark: Boolean = MaterialTheme.colorScheme.surface.luminance() <= 0.5f,
): Color {
    val opacity by AppSettings.glassOpacity.collectAsStateWithLifecycle()
    val base = if (dark) DARK_FILM else LIGHT_FILM
    return (GlassTint.colour(dark) ?: base).copy(alpha = (base.alpha * opacity).coerceIn(0f, 0.97f))
}

@Composable
fun alertTint(dark: Boolean = MaterialTheme.colorScheme.surface.luminance() <= 0.5f): Color =
    navGlassTint(dark).let { it.copy(alpha = (it.alpha * ALERT_FILM_GAIN).coerceAtMost(0.96f)) }

@Composable
fun navGlassHazeStyle(): HazeStyle {
    val tint = navGlassTint()
    val blurMul by AppSettings.aurenGlassBlur.collectAsStateWithLifecycle()
    val surface = MaterialTheme.colorScheme.surface
    return remember(tint, surface, blurMul) {
        HazeStyle(
            backgroundColor = surface,
            tints = listOf(HazeTint(tint)),
            blurRadius = (14.dp * blurMul.coerceIn(0.25f, 2.0f)).coerceIn(2.dp, 36.dp),
            noiseFactor = 0f,
        )
    }
}

@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val mode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val glassTint = if (mode == LiquidGlassMode.AUREN) {
        navGlassTint()
    } else {
        val base = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFFFAFAFA) else Color(0xFF121212)
        base.copy(alpha = SURFACE_OPACITY)
    }
    val shapeProvider = ShapeProvider { shape }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { if (mode == LiquidGlassMode.AUREN) NAV_GLASS_RIM else Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

@Composable
fun Modifier.liquidGlassRim(
    shape: CornerBasedShape,
    rim: Highlight = Highlight.Default,
): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { rim },
        ),
    )
}

/**
 * 1:1 Auden Liquid Glass surface over any [backdrop]: routes between UiUi/IPR dynamic [glassMaterial]
 * and [prismSurface] according to [GlassChoice].
 */
internal fun Modifier.glassSurface(
    backdrop: Backdrop,
    shape: CornerBasedShape,
    dark: Boolean,
    opacity: Float,
    blur: Float = 1f,
    castsShadow: Boolean = true,
    exported: LayerBackdrop? = null,
    role: GlassRole = GlassRole.BAR,
    fill: Color? = null,
): Modifier = if (GlassChoice.isPrism) {
    prismSurface(backdrop, shape, dark, opacity, role, blur, fill, castsShadow, exported)
} else {
    this
        .then(if (castsShadow) Modifier.glassDropShadow(shape, dark) else Modifier)
        .glassSideLine(shape, dark)
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { glassMaterial(dark, opacity, blur) },
            highlight = null,
            shadow = null,
            exportedBackdrop = exported,
            readsOutside = true,
        )
}

/**
 * Unified Liquid Glass modifier: automatically renders Low End (solid), Legacy (Kyant0),
 * or Auren (1:1 Auden IPR / Prism Liquid Glass) according to [AppSettings.liquidGlassMode].
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    refract: Boolean = true,
    edgeDepth: Float = 1f,
    dark: Boolean = MaterialTheme.colorScheme.surface.luminance() <= 0.5f,
    blur: Float = 1f,
    role: GlassRole = GlassRole.BAR,
): Modifier {
    if (!isGlassSupported()) return this
    val mode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    if (mode == LiquidGlassMode.LOW_END || reduceDynamicBlur) {
        return background(MaterialTheme.colorScheme.surface, shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }
    if (mode == LiquidGlassMode.AUREN) {
        val glassOpacity by AppSettings.glassOpacity.collectAsStateWithLifecycle()
        val aurenBlur by AppSettings.aurenGlassBlur.collectAsStateWithLifecycle()
        return glassSurface(
            backdrop = LocalAppBackdrop.current,
            shape = shape,
            dark = dark,
            opacity = glassOpacity,
            blur = (blur * aurenBlur).coerceIn(0.25f, 2f),
            exported = LocalGlassExport.current,
            role = role,
            fill = surfaceTint,
        )
    }
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val glassUltraSmooth by AppSettings.glassUltraSmooth.collectAsStateWithLifecycle()
    val isLight = !dark
    val themeTint = if (isLight) Color(0xFFFBFBFB) else Color(0xFF171717)
    val defaultAlpha = if (isLight) LIGHT_SURFACE_OPACITY else DARK_SURFACE_OPACITY
    val tintAlpha = if (glassUltraSmooth) ULTRA_SMOOTH_SURFACE_OPACITY else defaultAlpha
    val surfaceTintColor = surfaceTint?.let {
        if (glassUltraSmooth) it.copy(alpha = (it.alpha * 0.6f).coerceAtMost(ULTRA_SMOOTH_SURFACE_OPACITY)) else it
    } ?: themeTint.copy(alpha = tintAlpha)
    val rimHighlight = remember(isLight) {
        Highlight(
            width = 0.8.dp,
            style = HighlightStyle.Default(
                color = if (isLight) Color.White.copy(alpha = 0.60f) else Color(0xFFE8E8E8).copy(alpha = 0.33f),
                angle = 45f,
            ),
        )
    }
    val backdrop = LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = when {
        glassUltraSmooth -> ULTRA_SMOOTH_RESOLUTION_SCALE
        glassPerformance -> FROST_RESOLUTION_SCALE
        else -> GLASS_RESOLUTION_SCALE
    }
    val blurMul by AppSettings.aurenGlassBlur.collectAsStateWithLifecycle()
    val blurRadiusDp = when {
        glassUltraSmooth -> ULTRA_SMOOTH_BLUR_RADIUS_DP
        glassPerformance -> FROST_BLUR_RADIUS_DP
        else -> BLUR_RADIUS_DP
    } * blurMul.coerceIn(0.25f, 2.0f)
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val skipLens = !refract || glassPerformance || glassUltraSmooth

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (!skipLens) {
                colorControls(saturation = 1f + 0.5f * VIBRANCY)
            }
            blur(blurPx)
            if (!skipLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx * edgeDepth.coerceIn(0.25f, 1.5f),
                    depthEffect = false,
                    chromaticAberration = false,
                )
            }
        },
        highlight = { rimHighlight },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}

@Composable
fun Modifier.navGlass(shape: CornerBasedShape): Modifier = liquidGlass(shape)

@Composable
fun Modifier.alertGlass(shape: CornerBasedShape, blur: Float = 1f): Modifier =
    liquidGlass(shape, blur = blur, role = GlassRole.CARD)
