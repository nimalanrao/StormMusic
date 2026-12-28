/*
 * The glass rendering itself is Kyant0/backdrop (Apache-2.0), vendored at
 * [com.music.storm.ui.components.backdrop] — see that package for the
 * upstream attribution. This file is the integration glue, adapted from
 * EchoMusicApp/Echo-Music's GlassEffectConfig/Modifier.liquidGlass
 * (GPL-3.0), cut down from Echo's full per-component/vibrancy-slider config
 * to the single on/off switch Storm exposes in Settings. It is used by the
 * floating nav bar and, while enabled, the app-wide floating top controls.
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.GlassBarMetrics
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.data.settings.ZenithGlassSettings
import com.music.storm.ui.components.backdrop.Backdrop
import com.music.storm.ui.components.backdrop.GlassRim
import com.music.storm.ui.components.backdrop.backdrops.emptyBackdrop
import com.music.storm.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.storm.ui.components.backdrop.drawBackdrop
import com.music.storm.ui.components.backdrop.effects.blur
import com.music.storm.ui.components.backdrop.effects.colorControls
import com.music.storm.ui.components.backdrop.effects.lens
import com.music.storm.ui.components.backdrop.highlight.Highlight
import com.music.storm.ui.components.backdrop.highlight.HighlightElement
import com.music.storm.ui.components.backdrop.highlight.HighlightStyle
import com.music.storm.ui.components.backdrop.internal.ShapeProvider
import com.music.storm.ui.components.backdrop.isRuntimeShaderSupported
import com.music.storm.ui.components.backdrop.shadow.Shadow
import androidx.compose.ui.unit.dp

/** Whether the liquid glass nav bar is turned on — see [AppSettings.liquidGlass]. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 * The tab bar's travelling selection pill is the one reader; see
 * [com.music.storm.ui.components.floatingtabbar.GlassSelectionPill].
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/**
 * Warms up the Liquid Glass AGSL shader engine and native C++ CASDF library during
 * app launch so the first navbar/menu draw has zero shader-compilation hitch.
 */
fun preloadLiquidGlassEngine() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Pre-compiles TransitionRefractionShader, TransitionHighlightShader, LiquidMenuPortalShader
        // and loads libglasmio_liquid_menu_sdf.so via LiquidMenuNativeField.warmUp().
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

/** BitChord Legacy Liquid Glass tuned to match Storm's current Convx Liquid Glass aesthetic. */
private const val VIBRANCY = 2.0f
private const val BLUR_RADIUS_DP = 6.0f
private const val LENS_HEIGHT = 0.60f
private const val LENS_AMOUNT = 0.69f
private const val LENS_MAX_DP = 48f
private const val DARK_SURFACE_OPACITY = 0.50f
private const val LIGHT_SURFACE_OPACITY = 0.40f
private const val SURFACE_OPACITY = DARK_SURFACE_OPACITY

/**
 * Resolution fraction the glass surface records and processes its backdrop at.
 *
 * BitChord's 0.33f sweet spot: nine times fewer pixels than full resolution through
 * the colour matrix, blur and lens shader while staying crisp around refracted edges.
 */
private const val GLASS_RESOLUTION_SCALE = 0.33f

/**
 * The blur and resolution under [AppSettings.glassPerformance]. With no lens to
 * bend what is behind it, the frost alone has to break up a page's text, so it
 * is twice the radius — and that wider blur hides a smaller recording, which
 * cuts pixel throughput dramatically for smooth scrolling.
 */
private const val FROST_BLUR_RADIUS_DP = 14f
private const val FROST_RESOLUTION_SCALE = 0.20f

/**
 * Ultra Smooth mode: low-res translucent blur (~2% pixel fill rate) with no lens
 * shader or color matrix, paired with a 60fps animation lock.
 */
private const val ULTRA_SMOOTH_BLUR_RADIUS_DP = 10f
private const val ULTRA_SMOOTH_RESOLUTION_SCALE = 0.14f
private const val ULTRA_SMOOTH_SURFACE_OPACITY = 0.22f

/**
 * The hairline along a bar's edge, and what stands in for the glass rim
 * wherever the glass itself is not drawn.
 *
 * A surface filled with the theme's own `surface` colour has no edge of its own
 * against a dark page — it is the same near-black the page is. The glass gets
 * its edge from [Highlight], and this is that edge for everything that does not.
 */
internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

/**
 * Icon and label colour for content sitting on a glass surface.
 *
 * Glass shows whatever is behind it rather than the theme's surface colour, so
 * the usual onSurface greys have nothing dependable to sit against. Pure black
 * or white off the theme's luminance is the only tint that holds against
 * arbitrary artwork, and it is what Echo's own glass nav bar uses.
 */
@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/**
 * Selected-tab indicator colour for a glass surface: white in both themes.
 *
 * In light theme that is the inverse of [glassContentColor], a bright lift
 * behind a dark glyph. In dark theme it is a faint white lift over the bar's
 * dark glass rather than a black scrim pressed into it — the selected tab is
 * raised out of the bar, as on iOS, not sunk.
 */
@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    }

/** The selected tab's pill in dark theme, a step whiter than the bar. */
private const val DARK_INDICATOR_OPACITY = 0.14f

/**
 * A lightweight visual match for liquid glass over a stable background.
 *
 * This keeps the same translucent tint, directional highlight and hairline as
 * [liquidGlass], but intentionally performs no backdrop capture, blur, lens
 * refraction or shadow rendering. When Liquid Glass is disabled or unsupported,
 * [fallbackColor] preserves the control's existing filled appearance.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val shapeProvider = ShapeProvider { shape }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = SURFACE_OPACITY) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Just the rim of liquid glass — the directional [Highlight] that catches the
 * light along a glass edge — for a control that keeps its own fill.
 *
 * Over a flat, stable page the blur and lens of [liquidGlass] would sample a
 * single colour and change nothing a reader could see; the rim is the part
 * that reads as glass. No backdrop capture, so it costs a stroke. Nothing at
 * all while Liquid Glass is off or unsupported.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Renders this composable as a liquid glass surface sampling [LocalAppBackdrop]:
 * vibrancy, blur and lens refraction, then a theme-adaptive surface tint (light
 * glass on light theme, dark on dark). Returns the receiver unchanged on devices
 * without RenderEffect support — callers should still gate on [isGlassSupported]
 * to fall back to the regular Haze treatment there.
 *
 * Under "reduce dynamic blur" the surface is filled solid instead, which is what
 * that setting promises everywhere else in the app. It is checked here rather
 * than at each call site so there is one answer to it: [MainActivity] also stops
 * recording the backdrop layer when it is on, and a surface that still tried to
 * sample would be sampling a layer nothing is drawing into.
 *
 * Under [AppSettings.glassPerformance] the lens goes and the blur frosts instead,
 * for phones that can't spare the refraction shader. The vibrancy, tint, rim and
 * shadow are the same either way.
 *
 * [shape] is restricted to [CornerBasedShape] because the backdrop's lens effect
 * throws for any other shape type.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    /** Drawn over the glass in place of the theme's default tint, when set. */
    surfaceTint: Color? = null,
    refract: Boolean = true,
    edgeDepth: Float = 1f,
): Modifier {
    if (!isGlassSupported()) return this
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    if (reduceDynamicBlur) {
        return background(MaterialTheme.colorScheme.surface, shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }
    val mode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    if (mode == LiquidGlassMode.ZENITH) {
        return zenithLiquidGlass(shape = shape, surfaceTint = surfaceTint, refract = refract, edgeDepth = edgeDepth)
    }
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val glassUltraSmooth by AppSettings.glassUltraSmooth.collectAsStateWithLifecycle()
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val themeTint = if (isLight) {
        Color(0xFFFBFBFB)
    } else {
        Color(0xFF171717)
    }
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
    val blurRadiusDp = when {
        glassUltraSmooth -> ULTRA_SMOOTH_BLUR_RADIUS_DP
        glassPerformance -> FROST_BLUR_RADIUS_DP
        else -> BLUR_RADIUS_DP
    }
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val skipLens = glassPerformance || glassUltraSmooth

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
                    refractionAmount = lensAmountPx,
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

private val ZENITH_LIGHT_BODY = Color(0x87F8F8F8)
private val ZENITH_DARK_BODY = Color(0x1FFFFFFF)
private const val ZENITH_DARK_BODY_SHADE = 0.18f
private const val ZENITH_LIGHT_SATURATION = 2.1f
private const val ZENITH_DARK_SATURATION = 1.4f
private const val ZENITH_LIGHT_SHADOW = 0.07f
private const val ZENITH_BLUR_RADIUS_DP = 10f
private const val ZENITH_SURFACE_OPACITY = 0.30f

private fun Color.scaleAlpha(factor: Float): Color =
    copy(alpha = (alpha * factor).coerceIn(0f, 1f))

private fun Modifier.zenithGlassEdge(shape: CornerBasedShape, strength: Float = 1f): Modifier = drawWithContent {
    drawContent()
    val contactWidth = 0.5.dp.toPx()
    if (size.width <= contactWidth || size.height <= contactWidth) return@drawWithContent
    inset(contactWidth / 2f) {
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            brush = Brush.horizontalGradient(
                0.00f to Color.Black.copy(alpha = (0.35f * strength).coerceIn(0f, 1f)),
                0.50f to Color.Black.copy(alpha = (0.20f * strength).coerceIn(0f, 1f)),
                1.00f to Color.Black.copy(alpha = (0.35f * strength).coerceIn(0f, 1f)),
            ),
            style = Stroke(width = contactWidth),
        )
    }
    val ringInset = 0.8.dp.toPx()
    if (size.width > ringInset * 2f && size.height > ringInset * 2f) {
        inset(ringInset) {
            drawOutline(
                outline = shape.createOutline(size, layoutDirection, this),
                brush = Brush.verticalGradient(
                    0.00f to Color(0x40FFFFFF).scaleAlpha(strength),
                    0.14f to Color(0x0DFFFFFF).scaleAlpha(strength),
                    0.50f to Color(0x0A000000).scaleAlpha(strength),
                    0.86f to Color(0x0DFFFFFF).scaleAlpha(strength),
                    1.00f to Color(0x26FFFFFF).scaleAlpha(strength),
                ),
                style = Stroke(width = 0.6.dp.toPx()),
            )
        }
    }
}

/** 1:1 Zenith Liquid Glass rendering pipeline with iOS 27 AGSL [GlassRim] shader. */
@Composable
private fun Modifier.zenithLiquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color?,
    refract: Boolean,
    edgeDepth: Float,
): Modifier {
    val frosted by ZenithGlassSettings.frostedGlass.collectAsStateWithLifecycle()
    val clarity by ZenithGlassSettings.glassClarity.collectAsStateWithLifecycle()
    val custom by ZenithGlassSettings.glassCustom.collectAsStateWithLifecycle()
    val backdrop = LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val effectiveEdge = (if (edgeDepth > 1f) edgeDepth else GlassBarMetrics.layout.edgeDepth).coerceIn(1f, 2.5f)
    // Cap effective offscreen resolution at 0.75f to prevent GPU memory spikes & frame drops while keeping razor-sharp glass.
    val resolution = (clarity.resolutionScale * custom.quality).let { if (it.isFinite()) it.coerceIn(0.20f, 0.75f) else 0.35f }
    val rawBlurPx = with(density) { ZENITH_BLUR_RADIUS_DP.dp.toPx() } * resolution * clarity.blurScale * custom.blur
    val blurPx = if (rawBlurPx.isFinite()) rawBlurPx.coerceIn(0f, 48f) else 0f
    val rawLensHeight = with(density) { (0.5f * LENS_MAX_DP).dp.toPx() } * resolution *
        custom.refractionWidth * effectiveEdge
    val lensHeightPx = if (rawLensHeight.isFinite()) rawLensHeight.coerceIn(0f, 96f) else 0f
    val rawLensAmount = with(density) { (0.5f * LENS_MAX_DP).dp.toPx() } * resolution *
        clarity.lensScale * custom.refraction * (1f + (effectiveEdge - 1f) * 0.5f)
    val lensAmountPx = if (rawLensAmount.isFinite()) rawLensAmount.coerceIn(0f, 96f) else 0f
    val rainbowStrength = custom.rainbowStrength(clarity.chromatic).let { if (it.isFinite()) it.coerceIn(0f, 2f) else 0f }
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val useLens = !frosted && refract && lensHeightPx > 0.5f && lensAmountPx > 0.5f &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val highlightSpec = remember(custom.rim, effectiveEdge) {
        val rimWidth = 0.6.dp * (1f + (effectiveEdge - 1f) * 0.4f)
        Highlight.Default.copy(
            width = rimWidth,
            blurRadius = rimWidth / 2f,
            alpha = custom.rim.coerceIn(0f, 1f),
            style = HighlightStyle.Default(angle = 90f),
        )
    }
    val shadowSpec = remember(custom.shadow, isLightTheme) {
        if (isLightTheme && !frosted && custom.shadow > 0.01f) {
            Shadow(
                radius = 10.dp,
                offset = DpOffset(0.dp, 7.dp),
                color = Color.Black.copy(alpha = (ZENITH_LIGHT_SHADOW * custom.shadow).coerceIn(0f, 1f)),
            )
        } else {
            null
        }
    }
    val tintFactor = (clarity.tintAlpha * custom.tint / ZENITH_SURFACE_OPACITY).let { if (it.isFinite()) it.coerceIn(0f, 3f) else 1f }
    val baseSaturation = if (isLightTheme) ZENITH_LIGHT_SATURATION else ZENITH_DARK_SATURATION
    val saturation = ((if (frosted) 1.15f else baseSaturation * clarity.saturation / 1.5f) * custom.saturation)
        .let { if (it.isFinite()) it.coerceIn(0f, 3.5f) else 1.4f }
    val packageRim = isRuntimeShaderSupported()
    val rimSpec = remember(isLightTheme, custom.rim) { GlassRim.surface(isLightTheme).scaled(custom.rim.coerceIn(0f, 1f)) }
    val rimBlock: (() -> GlassRim?)? = if (packageRim) remember(rimSpec) { { rimSpec } } else null

    val glass = drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (saturation > 0.01f) colorControls(saturation = saturation)
            val finalBlur = (if (frosted) blurPx * 1.4f else blurPx).coerceAtMost(56f)
            if (finalBlur > 0.25f) blur(finalBlur)
            if (useLens) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = custom.depth,
                    chromaticAberration = rainbowStrength > 0f,
                    chromaticStrength = rainbowStrength,
                )
            }
        },
        highlight = { if (useLens) highlightSpec else null },
        shadow = { shadowSpec },
        innerShadow = null,
        onDrawSurface = {
            if (surfaceTint != null) {
                drawRect(color = surfaceTint, size = size)
            } else if (isLightTheme) {
                drawRect(color = ZENITH_LIGHT_BODY.scaleAlpha(tintFactor), size = size)
            } else {
                drawRect(color = Color.Black.copy(alpha = (ZENITH_DARK_BODY_SHADE * tintFactor).coerceIn(0f, 1f)), size = size)
                drawRect(color = ZENITH_DARK_BODY.scaleAlpha(tintFactor), size = size)
            }
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolution,
        rim = rimBlock,
    )
    return glass.zenithGlassEdge(shape, strength = custom.rim.coerceIn(0.25f, 1f))
}
