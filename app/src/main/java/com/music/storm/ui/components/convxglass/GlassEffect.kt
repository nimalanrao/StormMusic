package com.music.storm.ui.components.convxglass

import android.app.ActivityManager
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.ConvxGlassStyle
import com.music.storm.ui.components.convxglass.backdrop.Backdrop
import com.music.storm.ui.components.convxglass.backdrop.BackdropEffectScope
import com.music.storm.ui.components.convxglass.backdrop.backdrops.LayerBackdrop
import com.music.storm.ui.components.convxglass.backdrop.backdrops.emptyBackdrop
import com.music.storm.ui.components.convxglass.backdrop.drawBackdrop
import com.music.storm.ui.components.convxglass.backdrop.effects.blur
import com.music.storm.ui.components.convxglass.backdrop.effects.colorControls
import com.music.storm.ui.components.convxglass.backdrop.effects.lens
import com.music.storm.ui.components.convxglass.backdrop.highlight.Highlight
import com.music.storm.ui.components.convxglass.backdrop.highlight.HighlightStyle
import com.music.storm.ui.components.convxglass.backdrop.isRenderEffectSupported
import com.music.storm.ui.components.convxglass.backdrop.poolLens
import com.music.storm.ui.components.convxglass.backdrop.shadow.Shadow

/**
 * 1:1 port of Convx's [GlassEffectConfig] backed by [AppSettings].
 */
@Stable
data class GlassEffectConfig(
    val globalEnabled: Boolean = true,
    val vibrancy: Float = ConvxGlassTokens.MiniPlayerSaturation,
    val blurRadius: Float = ConvxGlassTokens.MiniPlayerBlurDp,
    val menuBackdropResolution: Float = 1f,
    val lensHeight: Float = ConvxGlassTokens.MiniPlayerLensHeight,
    val lensAmount: Float = ConvxGlassTokens.MiniPlayerLensAmount,
    val chromaticAberration: Boolean = false,
    val depthEffect: Boolean = false,
    val surfaceTintColor: Color = Color.Unspecified,
    val highlightColor: Color = Color.Unspecified,
    val highlightOpacity: Float = EdgeHighlightAlpha,
    val style: ConvxGlassStyle = ConvxGlassStyle.LIQUID,
    val puckColor: Color = Color.Unspecified,
    val puckOpacity: Float = ConvxGlassTokens.DarkSelectedPuckOpacity,
    val surfaceOpacity: Float = 0.5f,
    val adaptiveContrast: Boolean = true,
    val textColor: Color = Color.Unspecified,
    val miniPlayerEnabled: Boolean = true,
    val navBarEnabled: Boolean = true,
    val sidePanelEnabled: Boolean = true,
    val sidePanelVibrancy: Float = ConvxGlassTokens.SidePanelSaturation,
    val sidePanelBlurRadius: Float = ConvxGlassTokens.SidePanelBlurDp,
    val sidePanelLensHeight: Float = ConvxGlassTokens.SidePanelLensHeight,
    val sidePanelLensAmount: Float = ConvxGlassTokens.SidePanelLensAmount,
    val sidePanelColor: Color = Color.Unspecified,
    val sidePanelSurfaceOpacity: Float = ConvxGlassTokens.SidePanelTintOpacity,
    val sidePanelTextColor: Color = Color.Unspecified,
) {
    fun forSidePanel(isDark: Boolean? = null): GlassEffectConfig = copy(
        vibrancy = sidePanelVibrancy,
        blurRadius = sidePanelBlurRadius,
        lensHeight = sidePanelLensHeight,
        lensAmount = sidePanelLensAmount,
        surfaceTintColor = if (sidePanelColor.isSpecified || isDark == null) sidePanelColor
        else if (isDark) Color.Black else Color.White,
        surfaceOpacity = sidePanelSurfaceOpacity,
        textColor = sidePanelTextColor,
    )

    fun isEnabledFor(component: GlassComponent): Boolean =
        globalEnabled && when (component) {
            GlassComponent.MINI_PLAYER -> miniPlayerEnabled
            GlassComponent.NAV_BAR -> navBarEnabled
            GlassComponent.SIDE_PANEL -> sidePanelEnabled
        }

    val anyComponentEnabled: Boolean
        get() = globalEnabled
}

enum class GlassComponent {
    MINI_PLAYER,
    NAV_BAR,
    SIDE_PANEL,
}

internal const val LENS_MAX_DP = ConvxGlassTokens.MaxLensDp
internal const val MIN_GLASS_RESOLUTION_SCALE = 0.30f
internal const val FULL_QUALITY_BLUR_DP = 2.5f
internal val EdgeHighlightWidth = 0.8f.dp
private const val EdgeHighlightAlpha = 0.55f
private const val HighlightAngleMin = 25f
private const val HighlightAngleMax = 65f
internal const val HighlightAngleFrozen = (HighlightAngleMin + HighlightAngleMax) / 2f
private const val GlassThemeFadeMillis = 280
private val DarkRimWidth = 1.6.dp
private const val DarkRimAlpha = 0.32f

fun shouldUseTranslucentGlassFallback(style: ConvxGlassStyle, renderEffectSupported: Boolean): Boolean =
    style == ConvxGlassStyle.TRANSPARENT || !renderEffectSupported

fun glassResolutionScale(blurRadiusDp: Float): Float {
    val t = (blurRadiusDp / FULL_QUALITY_BLUR_DP).coerceIn(0f, 1f)
    return 1f - t * (1f - MIN_GLASS_RESOLUTION_SCALE)
}

fun isConvxGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

@Composable
fun isConvxGlassAllowed(): Boolean {
    if (!isConvxGlassSupported()) return false
    val context = LocalContext.current
    val lowRam = remember(context) {
        context.getSystemService(ActivityManager::class.java)?.isLowRamDevice ?: false
    }
    return !lowRam
}

fun glassSaturation(vibrancy: Float): Float = 1f + 0.5f * vibrancy.coerceIn(0f, 2f)

fun glassContentColorFor(behind: Color, tint: Color, opacity: Float): Color {
    val effective = if (tint.isSpecified) {
        lerp(behind, tint, opacity.coerceIn(0f, 1f))
    } else {
        behind
    }
    return if (effective.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White
}

/** Processed 1-layer shared backdrop shared by all glass surfaces matching blur & vibrancy. */
@Stable
class PooledGlass(
    val backdrop: LayerBackdrop,
    val blurRadiusDp: Float,
    val vibrancy: Float,
)

val LocalConvxGlassConfig = staticCompositionLocalOf { GlassEffectConfig() }
val LocalConvxAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalConvxPooledGlass = staticCompositionLocalOf<PooledGlass?> { null }
val LocalConvxBackdropFrozen = staticCompositionLocalOf<() -> Boolean> { { false } }
val LocalConvxAmbientColor = staticCompositionLocalOf { Color.Unspecified }

@Composable
fun rememberStormGlassConfig(isDarkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() <= 0.5f): GlassEffectConfig {
    val globalEnabled by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val vibrancy by AppSettings.convxGlassVibrancy.collectAsStateWithLifecycle()
    val blurRadius by AppSettings.convxGlassBlurRadius.collectAsStateWithLifecycle()
    val menuResolution by AppSettings.convxMenuBackdropResolution.collectAsStateWithLifecycle()
    val lensHeight by AppSettings.convxGlassLensHeight.collectAsStateWithLifecycle()
    val lensAmount by AppSettings.convxGlassLensAmount.collectAsStateWithLifecycle()
    val chromaticAberration by AppSettings.convxGlassChromaticAberration.collectAsStateWithLifecycle()
    val depthEffect by AppSettings.convxGlassDepthEffect.collectAsStateWithLifecycle()
    val surfaceTintInt by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()
    val surfaceOpacity by AppSettings.convxGlassSurfaceOpacity.collectAsStateWithLifecycle()
    val style by AppSettings.convxGlassStyle.collectAsStateWithLifecycle()
    val puckColorInt by AppSettings.convxGlassPuckColor.collectAsStateWithLifecycle()
    val puckOpacity by AppSettings.convxGlassPuckOpacity.collectAsStateWithLifecycle()
    val highlightColorInt by AppSettings.convxGlassHighlightColor.collectAsStateWithLifecycle()
    val highlightOpacity by AppSettings.convxGlassHighlightOpacity.collectAsStateWithLifecycle()
    val adaptiveContrast by AppSettings.convxGlassAdaptiveContrast.collectAsStateWithLifecycle()
    val textColorInt by AppSettings.convxGlassTextColor.collectAsStateWithLifecycle()
    val miniPlayerEnabled by AppSettings.convxGlassMiniPlayerEnabled.collectAsStateWithLifecycle()
    val navBarEnabled by AppSettings.convxGlassNavBarEnabled.collectAsStateWithLifecycle()
    val sidePanelEnabled by AppSettings.convxGlassSidePanelEnabled.collectAsStateWithLifecycle()
    val sidePanelVibrancy by AppSettings.convxGlassSidePanelVibrancy.collectAsStateWithLifecycle()
    val sidePanelBlurRadius by AppSettings.convxGlassSidePanelBlurRadius.collectAsStateWithLifecycle()
    val sidePanelLensHeight by AppSettings.convxGlassSidePanelLensHeight.collectAsStateWithLifecycle()
    val sidePanelLensAmount by AppSettings.convxGlassSidePanelLensAmount.collectAsStateWithLifecycle()
    val sidePanelColorInt by AppSettings.convxGlassSidePanelColor.collectAsStateWithLifecycle()
    val sidePanelSurfaceOpacity by AppSettings.convxGlassSidePanelSurfaceOpacity.collectAsStateWithLifecycle()
    val sidePanelTextColorInt by AppSettings.convxGlassSidePanelTextColor.collectAsStateWithLifecycle()

    val resolvedTint = resolveGlassTint(
        surfaceTintInt,
        isDarkTheme,
        GlassTintTokens.DefaultSurfaceDark,
        GlassTintTokens.DefaultSurfaceLight,
    )
    val resolvedPuck = resolveGlassTint(
        puckColorInt,
        isDarkTheme,
        GlassTintTokens.DefaultPuckDark,
        GlassTintTokens.DefaultPuckLight,
    )
    val resolvedHighlight = resolveGlassTint(
        highlightColorInt,
        isDarkTheme,
        GlassTintTokens.DefaultHighlightDark,
        GlassTintTokens.DefaultHighlightLight,
    )
    val fallbackTextColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)

    return remember(
        globalEnabled, reduceBlur, vibrancy, blurRadius, menuResolution,
        lensHeight, lensAmount, chromaticAberration, depthEffect,
        surfaceTintInt, surfaceOpacity, style, puckColorInt, puckOpacity,
        highlightColorInt, highlightOpacity, adaptiveContrast, textColorInt,
        miniPlayerEnabled, navBarEnabled, sidePanelEnabled,
        sidePanelVibrancy, sidePanelBlurRadius, sidePanelLensHeight, sidePanelLensAmount,
        sidePanelColorInt, sidePanelSurfaceOpacity, sidePanelTextColorInt, isDarkTheme,
    ) {
        GlassEffectConfig(
            globalEnabled = globalEnabled && !reduceBlur,
            vibrancy = vibrancy,
            blurRadius = blurRadius,
            menuBackdropResolution = menuResolution,
            lensHeight = lensHeight,
            lensAmount = lensAmount,
            chromaticAberration = chromaticAberration,
            depthEffect = depthEffect,
            surfaceTintColor = resolvedTint,
            surfaceOpacity = surfaceOpacity.coerceIn(0f, 1f),
            highlightColor = resolvedHighlight,
            highlightOpacity = highlightOpacity.coerceIn(0f, 1f),
            style = style,
            puckColor = resolvedPuck,
            puckOpacity = puckOpacity.coerceIn(0f, 1f),
            adaptiveContrast = adaptiveContrast,
            textColor = if (textColorInt == 0) {
                if (adaptiveContrast) Color.Unspecified else fallbackTextColor
            } else Color(textColorInt),
            miniPlayerEnabled = miniPlayerEnabled,
            navBarEnabled = navBarEnabled,
            sidePanelEnabled = sidePanelEnabled,
            sidePanelVibrancy = sidePanelVibrancy,
            sidePanelBlurRadius = sidePanelBlurRadius,
            sidePanelLensHeight = sidePanelLensHeight,
            sidePanelLensAmount = sidePanelLensAmount,
            sidePanelColor = if (sidePanelColorInt == 0) Color.Unspecified else Color(sidePanelColorInt),
            sidePanelSurfaceOpacity = sidePanelSurfaceOpacity.coerceIn(0f, 1f),
            sidePanelTextColor = if (sidePanelTextColorInt == 0) fallbackTextColor else Color(sidePanelTextColorInt),
        )
    }
}

private fun resolveGlassTint(
    customColor: Int,
    isDark: Boolean,
    darkDefault: Color,
    lightDefault: Color,
): Color = when {
    customColor != 0 -> Color(customColor)
    isDark -> darkDefault
    else -> lightDefault
}

/**
 * 1:1 port of Convx's ultra-smooth single-layer [Modifier.liquidGlass].
 * Samples [LocalConvxPooledGlass] (single pass for up to 8 surfaces at 0.35x) whenever
 * the surface matches pool blur/vibrancy and dispersion is off.
 */
@Composable
fun Modifier.convxLiquidGlass(
    config: GlassEffectConfig = LocalConvxGlassConfig.current,
    shape: CornerBasedShape = RoundedCornerShape(0.dp),
    applyEdgeEffects: Boolean = true,
    blurRadiusDp: Float = config.blurRadius,
    highlightAlpha: Float = EdgeHighlightAlpha,
    backdropScale: Float = glassResolutionScale(blurRadiusDp),
    frozen: () -> Boolean = LocalConvxBackdropFrozen.current,
    loopBucket: (() -> Int)? = null,
    rimTintColor: Color = Color.Unspecified,
    outerShadow: Boolean = true,
    backdropOverride: Backdrop? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    if (!config.globalEnabled || !isConvxGlassAllowed()) {
        val base = GlassTintTokens.glassBaseColor(isDark)
        val tint = config.surfaceTintColor.takeIf { it.isSpecified }
        return this.clip(shape)
            .background(base.copy(alpha = 0.85f))
            .then(if (tint != null) Modifier.background(tint.copy(alpha = config.surfaceOpacity.coerceIn(0f, 1f))) else Modifier)
    }
    val pool = if (backdropOverride == null) LocalConvxPooledGlass.current else null
    val usePool = pool != null &&
        blurRadiusDp == pool.blurRadiusDp &&
        config.vibrancy == pool.vibrancy &&
        !config.chromaticAberration
    val backdrop = backdropOverride ?: if (usePool) pool.backdrop else LocalConvxAppBackdrop.current
    val density = LocalDensity.current
    val resolutionScale = if (usePool) 1f else backdropScale.coerceIn(0.05f, 1f)
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val saturation = glassSaturation(config.vibrancy)
    val lensHeightPx = with(density) { (config.lensHeight * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (config.lensAmount * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val ambientColor = LocalConvxAmbientColor.current
    val baseSurfaceColor = GlassTintTokens.glassBaseColor(isDark)
    val baseSurfaceOpacity = if (config.surfaceTintColor.isSpecified) 0f else if (isDark) {
        GlassTintTokens.BaseSurfaceOpacityDark
    } else {
        GlassTintTokens.BaseSurfaceOpacityLight
    }

    val isHeroContext = ambientColor.isSpecified && !ambientColor.isHueless()
    val tintColor = when {
        config.surfaceTintColor.isSpecified -> config.surfaceTintColor
        isHeroContext -> ambientColor
        else -> GlassTintTokens.neutralTintColor(isDark)
    }
    val tintOpacity = when {
        config.surfaceTintColor.isSpecified -> config.surfaceOpacity.coerceIn(0f, 1f)
        isHeroContext -> GlassTintTokens.heroTintOpacity(isDark)
        else -> 1f
    }
    val effectiveTintAlpha = (tintColor.alpha * tintOpacity).coerceIn(0f, 1f)

    val glassFade = tween<Color>(GlassThemeFadeMillis)
    val animBaseColor = animateColorAsState(baseSurfaceColor.copy(alpha = baseSurfaceOpacity), glassFade, label = "convxGlassBase")
    val animTintColor = animateColorAsState(tintColor.copy(alpha = effectiveTintAlpha), glassFade, label = "convxGlassTint")

    if (shouldUseTranslucentGlassFallback(config.style, isRenderEffectSupported())) {
        return this
            .clip(shape)
            .background(baseSurfaceColor.copy(alpha = baseSurfaceOpacity))
            .background(tintColor.copy(alpha = effectiveTintAlpha))
    }

    val animatedHighlightAngle = HighlightAngleFrozen
    val shapeBlock: () -> Shape = remember(shape) { { shape } }
    val plainBlur = config.style == ConvxGlassStyle.BLUR

    val effectsBlock: BackdropEffectScope.() -> Unit = remember(
        saturation,
        blurPx,
        applyEdgeEffects,
        plainBlur,
        lensHeightPx,
        lensAmountPx,
        config.depthEffect,
        config.chromaticAberration,
        usePool,
    ) {
        {
            if (!usePool && saturation != 1f) {
                colorControls(saturation = saturation)
            }
            if (!usePool && blurPx > 0f) {
                blur(blurPx)
            }
            if (!plainBlur &&
                applyEdgeEffects &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (lensHeightPx > 0f || lensAmountPx > 0f)
            ) {
                if (usePool) {
                    poolLens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = config.depthEffect,
                    )
                } else {
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = config.depthEffect,
                        chromaticAberration = config.chromaticAberration,
                    )
                }
            }
        }
    }

    val isHeroContextForPluck = (ambientColor.isSpecified && !ambientColor.isHueless()) || rimTintColor.isSpecified
    val rimColor = when {
        config.highlightColor.isSpecified -> config.highlightColor
        rimTintColor.isSpecified -> rimTintColor
        else -> GlassTintTokens.pluckColor(isDark, ambientColor)
    }
    val baseHighlightAlpha = when {
        highlightAlpha != EdgeHighlightAlpha -> highlightAlpha
        else -> GlassTintTokens.pluckOpacity(isDark, isHeroContextForPluck)
    }
    val rimAlpha = (baseHighlightAlpha * (config.highlightOpacity / EdgeHighlightAlpha)).coerceIn(0f, 1f)
    val animRim = animateColorAsState(rimColor.copy(alpha = rimAlpha), glassFade, label = "convxGlassRim")

    val highlightBlock: (() -> Highlight?)? = remember(applyEdgeEffects, plainBlur, rimTintColor, animatedHighlightAngle) {
        if (applyEdgeEffects && !plainBlur) {
            {
                Highlight(
                    width = EdgeHighlightWidth,
                    style = HighlightStyle.Default(
                        color = animRim.value,
                        angle = animatedHighlightAngle,
                    ),
                )
            }
        } else {
            null
        }
    }

    val shadowBlock: (() -> Shadow?)? = remember(applyEdgeEffects, usePool, outerShadow) {
        if (applyEdgeEffects && !usePool && outerShadow) ({ Shadow.Default }) else null
    }

    val darkRimAlpha = (DarkRimAlpha * (config.highlightOpacity / EdgeHighlightAlpha)).coerceIn(0f, 1f)

    val surfaceBlock: DrawScope.() -> Unit = remember(usePool, shape) {
        {
            val outline = if (usePool) shape.createOutline(size, layoutDirection, this) else null
            val base = animBaseColor.value
            if (base.alpha > 0f) {
                if (outline != null) drawOutline(outline, base) else drawRect(color = base, size = size)
            }
            val tint = animTintColor.value
            if (tint.alpha > 0f) {
                if (outline != null) drawOutline(outline, tint) else drawRect(color = tint, size = size)
            }
        }
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = shapeBlock,
        effects = effectsBlock,
        highlight = highlightBlock,
        shadow = shadowBlock,
        onDrawSurface = surfaceBlock,
        backdropScale = resolutionScale,
        frozen = frozen,
        loopBucket = loopBucket,
    ).then(
        if (applyEdgeEffects && !plainBlur && darkRimAlpha > 0f) {
            Modifier.outerDarkRim(
                shape = shape,
                width = DarkRimWidth,
                alpha = darkRimAlpha,
                angle = animatedHighlightAngle,
                insideOnly = usePool,
            )
        } else {
            Modifier
        }
    )
}
