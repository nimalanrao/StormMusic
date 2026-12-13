package com.music.storm.ui.components.convxglass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Saturation floor matching Convx's HeroTheme (0.08f). */
fun Color.isHueless(): Boolean {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    return hsl[1] < 0.08f
}

/** 1:1 Convx glass physics & metric tokens. */
object ConvxGlassTokens {
    const val MaxLensDp = 48f
    const val SidePanelBlurDp = 2f
    const val SidePanelSaturation = 1.2f
    const val SidePanelLensHeight = 0.4f
    const val SidePanelLensAmount = 0.6f
    const val SidePanelTintOpacity = 0.75f
    const val MiniPlayerBlurDp = 3f
    const val MiniPlayerSaturation = 2f
    const val MiniPlayerLensHeight = 0.6f
    const val MiniPlayerLensAmount = 0.69f
    const val DarkSurfaceLift = 0.15f
    const val DarkSelectedPuckOpacity = 0.8f
    const val SidePanelHighlightOpacity = 0.3f
    const val MiniPlayerHighlightOpacity = 0.3f
}

/** 1:1 port of Convx's GlassTintTokens. */
object GlassTintTokens {
    val SurfaceBaseDark = Color(0xFF171717)
    val SurfaceBaseLight = Color(0xFFF5F5F7)

    val TintNeutralDark = Color(0xFFEBEBF5).copy(alpha = 0f)
    val TintNeutralLight = Color(0xFF3C3C43).copy(alpha = 0.05f)

    const val HeroTintOpacityDark = 0f
    const val HeroTintOpacityLight = 0.25f

    val AccentSelectedRedDark = Color(0xFFFF453A)
    val AccentSelectedRedLight = Color(0xFFFF3B30)

    val IconOpaqueBlackishLight = Color(0xFF111111)
    val TitleOpaqueBlackishLight = Color(0xFF000000)
    val TabLabelOpaqueBlackishLight = Color(0xFF1C1C1E)

    val PluckDefaultDark = Color(0xFFFFFFFF)
    val PluckDefaultLight = Color(0xFFFFFFFF)
    const val PluckAlphaNeutralDark = 0.30f
    const val PluckAlphaNeutralLight = 0.40f
    const val PluckAlphaHeroDark = 0.48f
    const val PluckAlphaHeroLight = 0.55f

    val BorderDark = Color(0xFFFFFFFF).copy(alpha = 0.12f)
    val BorderLight = Color(0xFF000000).copy(alpha = 0.08f)

    const val IconDimOpacity = 0.85f
    const val TitleDimOpacity = 0.92f
    const val UnselectedTabLabelOpacity = 0.75f
    const val SelectedTabLabelOpacity = 0.92f
    const val DragHandleOpacity = 0.30f
    const val SecondaryLabelAlpha = 0.60f

    val DefaultSurfaceDark = Color(0xFF171717)
    const val DefaultSurfaceOpacityDark = 0.50f
    val DefaultPuckDark = Color(0xFF2E2E2E)
    const val DefaultPuckOpacityDark = 0.80f
    val DefaultHighlightDark = Color(0xFFE8E8E8)
    const val DefaultHighlightOpacityDark = 0.33f
    val DefaultSurfaceLight = Color(0xFFFBFBFB)
    const val DefaultSurfaceOpacityLight = 0.40f
    val DefaultPuckLight = Color(0xFFD1D1D1)
    const val DefaultPuckOpacityLight = 0.67f
    val DefaultHighlightLight = Color.White
    const val DefaultHighlightOpacityLight = 0.60f

    const val NavVibrancy = 2.0f
    const val NavBlurDp = 3f
    const val NavLensHeight = 0.60f
    const val NavLensAmount = 0.69f
    const val OtherLensHeight = 0.35f
    const val OtherLensAmount = 0.40f

    const val BaseSurfaceOpacityDark = 0.15f
    const val BaseSurfaceOpacityLight = 0.40f

    val ShadowColorDark = Color(0x59000000)
    val ShadowColorLight = Color(0x1F000000)

    fun glassBaseColor(isDark: Boolean): Color = if (isDark) Color.White else SurfaceBaseLight

    fun baseSurfaceColor(isDark: Boolean): Color =
        if (isDark) SurfaceBaseDark else SurfaceBaseLight

    fun neutralTintColor(isDark: Boolean): Color =
        if (isDark) TintNeutralDark else TintNeutralLight

    fun heroTintOpacity(isDark: Boolean): Float =
        if (isDark) HeroTintOpacityDark else HeroTintOpacityLight

    fun selectedRedColor(isDark: Boolean): Color =
        if (isDark) AccentSelectedRedDark else AccentSelectedRedLight

    fun borderColor(isDark: Boolean): Color =
        if (isDark) BorderDark else BorderLight

    fun pluckColor(
        isDark: Boolean,
        ambientColor: Color = Color.Unspecified,
        rimTintColor: Color = Color.Unspecified,
    ): Color = when {
        rimTintColor.isSpecified -> rimTintColor
        ambientColor.isSpecified && !ambientColor.isHueless() -> {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(ambientColor.toArgb(), hsl)
            hsl[1] = hsl[1].coerceIn(0.40f, 0.55f)
            hsl[2] = if (isDark) hsl[2].coerceIn(0.62f, 0.74f) else hsl[2].coerceIn(0.75f, 0.90f)
            Color(ColorUtils.HSLToColor(hsl))
        }
        else -> if (isDark) PluckDefaultDark else PluckDefaultLight
    }

    fun pluckOpacity(isDark: Boolean, isHeroContext: Boolean): Float =
        if (isDark) {
            if (isHeroContext) PluckAlphaHeroDark else PluckAlphaNeutralDark
        } else {
            if (isHeroContext) PluckAlphaHeroLight else PluckAlphaNeutralLight
        }

    fun glassContentColor(
        isDark: Boolean,
        activeTint: Color = Color.Unspecified,
        isSelected: Boolean = false,
        isTitle: Boolean = false,
        isUnselectedTabLabel: Boolean = false,
        overrideRedForSelection: Boolean = true,
    ): Color {
        if (isSelected && overrideRedForSelection) {
            val red = selectedRedColor(isDark)
            val alpha = if (isDark) {
                if (isTitle || isUnselectedTabLabel) SelectedTabLabelOpacity else IconDimOpacity
            } else {
                1.0f
            }
            return red.copy(alpha = alpha)
        }

        if (!isDark) {
            return when {
                isTitle -> TitleOpaqueBlackishLight
                isUnselectedTabLabel -> TabLabelOpaqueBlackishLight
                else -> IconOpaqueBlackishLight
            }
        }

        val dimAlpha = when {
            isTitle -> TitleDimOpacity
            isUnselectedTabLabel -> UnselectedTabLabelOpacity
            else -> IconDimOpacity
        }

        val effectiveTint = if (activeTint.isSpecified && !activeTint.isHueless()) {
            activeTint
        } else {
            neutralTintColor(isDark = true)
        }

        val shifted = if (effectiveTint.isSpecified && !effectiveTint.isHueless()) {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(effectiveTint.toArgb(), hsl)
            val targetHsl = FloatArray(3)
            targetHsl[0] = hsl[0]
            targetHsl[1] = hsl[1].coerceIn(0.18f, 0.38f)
            targetHsl[2] = if (isTitle) 0.96f else 0.92f
            Color(ColorUtils.HSLToColor(targetHsl))
        } else {
            if (isTitle) Color(0xFFFFFFFF) else Color(0xFFEBEBF5)
        }

        return shifted.copy(alpha = dimAlpha)
    }
}

/** 1:1 port of Convx's outerDarkRim specular rim counterpart. */
fun Modifier.outerDarkRim(
    shape: Shape,
    width: Dp = 1.6.dp,
    alpha: Float = 0.32f,
    angle: Float = 45f,
    insideOnly: Boolean = false,
): Modifier = drawWithCache {
    val inset = if (insideOnly) width.toPx() / 4f else 0f
    val outline = shape.createOutline(
        Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
        layoutDirection,
        this,
    )
    val stroke = Stroke(width = if (insideOnly) width.toPx() / 2f else width.toPx())
    val center = Offset(size.width / 2f, size.height / 2f)
    fun flankBrush(axisDeg: Float): Brush {
        val a = axisDeg * (PI / 180f).toFloat()
        val dir = Offset(cos(a), sin(a))
        val reach = dir * (abs(dir.x) * size.width + abs(dir.y) * size.height) / 2f
        return Brush.linearGradient(
            0f to Color.Black.copy(alpha = alpha),
            0.5f to Color.Transparent,
            1f to Color.Black.copy(alpha = alpha),
            start = center - reach,
            end = center + reach,
        )
    }
    val firstBrush = flankBrush(angle)
    val secondBrush = flankBrush(angle + 90f)
    onDrawWithContent {
        drawContent()
        translate(inset, inset) {
            drawOutline(outline = outline, brush = firstBrush, style = stroke)
            drawOutline(outline = outline, brush = secondBrush, style = stroke)
        }
    }
}
