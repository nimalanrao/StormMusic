package com.music.storm.ui.theme

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.R
import com.music.storm.data.fonts.StormFontRepository
import com.music.storm.data.settings.AppFont
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.ConvxGlassStyle
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassDimensions
import io.github.neoruaa.glasmio.core.GlasmioShapes
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.normalizeGlassBlurStrength
import io.github.neoruaa.glasmio.core.normalizeGlassChromaticAberration
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassRefractionStrength
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

// 1:1 Melzo Spotify Redesign tokens (ported from prakha194/Melzo).
val MelzoAccent = Color(0xFF1ED760)
val MelzoBackground = Color(0xFF121212)
val MelzoCardSurface = Color(0xFF242424)
val MelzoMuted = Color(0xFFB3B3B3)

val LocalMelzoTheme = androidx.compose.runtime.staticCompositionLocalOf { false }

private val MelzoColors = darkColorScheme(
    primary = MelzoAccent,
    onPrimary = Color.Black,
    primaryContainer = MelzoAccent,
    onPrimaryContainer = Color.Black,
    secondary = Color.White,
    onSecondary = MelzoBackground,
    secondaryContainer = Color(0xFF2A2A2A),
    onSecondaryContainer = Color.White,
    background = MelzoBackground,
    onBackground = Color.White,
    surface = Color(0xFF181818),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = MelzoMuted,
    surfaceContainerLowest = MelzoBackground,
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF3E3E3E),
    outline = Color(0xFF727272),
    outlineVariant = Color(0xFF3E3E3E),
    error = Color(0xFFF3727F),
    surfaceTint = Color.Transparent,
)

val MelzoSans = FontFamily(
    Font(R.font.melzo_sans, FontWeight.W400),
    Font(R.font.melzo_sans, FontWeight.W500),
    Font(R.font.melzo_sans, FontWeight.W600),
    Font(R.font.melzo_sans, FontWeight.W700),
    Font(R.font.melzo_sans, FontWeight.W800),
)

private val MelzoTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 32.sp, letterSpacing = (-0.4).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 28.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, letterSpacing = (-0.2).sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = (-0.1).sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = (-0.1).sp),
).withFamily(MelzoSans)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0D0F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF2C2C2E),
)

private val LightColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF7F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0xFFE5E5EA),
)

/**
 * SF Pro Display, the face Apple Music itself is set in, drawn one weight
 * lighter than it is asked for.
 *
 * Measured against Apple Music's own screens, every weight here came out a
 * cut heavier than the same text there: its titles are Semibold where these
 * asked for Bold, its metadata Medium where these asked for Semibold. The
 * shift is made once, in the family, so it reaches the type scale and every
 * weight set in place alike and keeps the steps between them: Heavy draws
 * Bold, Bold draws Semibold, Semibold draws Medium, Medium draws Regular.
 * Regular stays Regular — no lighter cut is bundled, and Apple's body text is
 * Regular too. A FontWeight in this app therefore names the step it sits at in
 * the scale, not the cut it draws.
 *
 * Compose synthesises nothing, so a weight outside these falls back to the
 * nearest one listed.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_regular, FontWeight.W500),
    Font(R.font.sf_pro_display_medium, FontWeight.W600),
    Font(R.font.sf_pro_display_semibold, FontWeight.W700),
    Font(R.font.sf_pro_display_bold, FontWeight.W800),
)

/*
 * Letter spacing measured off Apple Music's own screens: the spacing the
 * bundled Display cut needs, at the weight it draws, to set a line to the
 * width Apple sets it. Apple sets text under 20pt in SF Pro Text, which is
 * spaced looser than Display, so the small sizes open up — about +0.25 to
 * +0.4 at 12 to 14 — and the spacing closes as the size grows, to just under
 * nothing for semibold titles at 18 to 24. The large titles had nothing to
 * measure against and follow the same trend.
 */
private val StormTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.25).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = 0.05.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = 0.3.sp),
).withFamily(SFProDisplay)

/**
 * SF Pro Display as the app first shipped it, before [SFProDisplay] moved every
 * weight a cut lighter: each weight draws its own cut, Heavy included. Kept for
 * [AppFont.LEGACY].
 */
val SFProDisplayLegacy = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

// Heavy, tight typography — the original scale [AppFont.LEGACY] restores.
private val LegacyTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
).withFamily(SFProDisplayLegacy)

/** Applies [family] plus user letter spacing, font size scale, and weight offset. */
private fun Typography.withCustomization(
    family: FontFamily?,
    letterSpacingDeltaSp: Float,
    sizeScale: Float,
    weightOffset: Int,
): Typography {
    fun TextStyle.customized(): TextStyle {
        val baseSpacing = if (letterSpacing.isSp) letterSpacing.value else 0f
        val newSpacing = if (letterSpacingDeltaSp != 0f) (baseSpacing + letterSpacingDeltaSp).sp else letterSpacing
        val newSize = if (sizeScale != 1f && fontSize.isSp) (fontSize.value * sizeScale).sp else fontSize
        val newLineHeight = if (sizeScale != 1f && lineHeight.isSp) (lineHeight.value * sizeScale).sp else lineHeight
        val newWeight = if (weightOffset != 0) {
            val baseW = (fontWeight ?: FontWeight.Normal).weight
            val shifted = (baseW + weightOffset * 100).coerceIn(200, 900)
            FontWeight(shifted)
        } else {
            fontWeight
        }
        return copy(
            fontFamily = family ?: fontFamily,
            letterSpacing = newSpacing,
            fontSize = newSize,
            lineHeight = newLineHeight,
            fontWeight = newWeight,
        )
    }
    return Typography(
        displayLarge = displayLarge.customized(),
        displayMedium = displayMedium.customized(),
        displaySmall = displaySmall.customized(),
        headlineLarge = headlineLarge.customized(),
        headlineMedium = headlineMedium.customized(),
        headlineSmall = headlineSmall.customized(),
        titleLarge = titleLarge.customized(),
        titleMedium = titleMedium.customized(),
        titleSmall = titleSmall.customized(),
        bodyLarge = bodyLarge.customized(),
        bodyMedium = bodyMedium.customized(),
        bodySmall = bodySmall.customized(),
        labelLarge = labelLarge.customized(),
        labelMedium = labelMedium.customized(),
        labelSmall = labelSmall.customized(),
    )
}

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun StormTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isMelzoTheme: Boolean = false,
    font: AppFont = AppFont.DEFAULT,
    content: @Composable () -> Unit,
) {
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val glassChromaticAberration by AppSettings.glassChromaticAberration.collectAsStateWithLifecycle()
    val glassRefractionStrength by AppSettings.glassRefractionStrength.collectAsStateWithLifecycle()
    val glassBlurStrength by AppSettings.glassBlurStrength.collectAsStateWithLifecycle()
    val customGlassSurfaceTint by AppSettings.convxGlassSurfaceTintColor.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val fontLetterSpacing by AppSettings.fontLetterSpacing.collectAsStateWithLifecycle()
    val fontSizeScale by AppSettings.fontSizeScale.collectAsStateWithLifecycle()
    val fontWeightOffset by AppSettings.fontWeightOffset.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(context) { StormFontRepository.init(context) }
    val activeFontId by StormFontRepository.activeFontId.collectAsStateWithLifecycle()
    val customFontFamily by StormFontRepository.activeFontFamily.collectAsStateWithLifecycle()

    // Smoothly fade all text out, swap the typeface at the midpoint, and fade back in
    // whenever the listener switches Storm Fonts instead of snapping instantly.
    var displayedFontFamily by remember { mutableStateOf(customFontFamily) }
    var lastFontKey by remember { mutableStateOf(activeFontId) }
    val textFadeAlpha = remember { Animatable(1f) }
    LaunchedEffect(activeFontId, customFontFamily, reduceAnimation) {
        if (activeFontId == lastFontKey) {
            displayedFontFamily = customFontFamily
            if (textFadeAlpha.value != 1f) textFadeAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        lastFontKey = activeFontId
        if (reduceAnimation) {
            displayedFontFamily = customFontFamily
            textFadeAlpha.snapTo(1f)
        } else {
            textFadeAlpha.animateTo(0f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            displayedFontFamily = customFontFamily
            textFadeAlpha.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        }
    }
    val textAlpha = textFadeAlpha.value.coerceIn(0f, 1f)

    val darkProgress by animateFloatAsState(
        targetValue = if (darkTheme) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceAnimation) 0 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "stormThemeFade",
    )
    val melzoProgress by animateFloatAsState(
        targetValue = if (isMelzoTheme) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceAnimation) 0 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "melzoThemeFade",
    )
    val baseColorScheme = when {
        darkProgress <= 0.001f -> LightColors
        darkProgress >= 0.999f -> DarkColors
        else -> lerpColorScheme(LightColors, DarkColors, darkProgress)
    }
    val rawColorScheme = when {
        melzoProgress <= 0.001f -> baseColorScheme
        melzoProgress >= 0.999f -> MelzoColors
        else -> lerpColorScheme(baseColorScheme, MelzoColors, melzoProgress)
    }
    val stormColorScheme = if (textAlpha >= 0.999f) {
        rawColorScheme
    } else {
        rawColorScheme.copy(
            onPrimary = rawColorScheme.onPrimary.copy(alpha = rawColorScheme.onPrimary.alpha * textAlpha),
            onSecondary = rawColorScheme.onSecondary.copy(alpha = rawColorScheme.onSecondary.alpha * textAlpha),
            onTertiary = rawColorScheme.onTertiary.copy(alpha = rawColorScheme.onTertiary.alpha * textAlpha),
            onBackground = rawColorScheme.onBackground.copy(alpha = rawColorScheme.onBackground.alpha * textAlpha),
            onSurface = rawColorScheme.onSurface.copy(alpha = rawColorScheme.onSurface.alpha * textAlpha),
            onSurfaceVariant = rawColorScheme.onSurfaceVariant.copy(alpha = rawColorScheme.onSurfaceVariant.alpha * textAlpha),
        )
    }
    val baseTypography = if (isMelzoTheme) MelzoTypography else StormTypography
    val stormTypography = remember(
        baseTypography,
        displayedFontFamily,
        fontLetterSpacing,
        fontSizeScale,
        fontWeightOffset,
    ) {
        if (displayedFontFamily != null || fontLetterSpacing != 0f || fontSizeScale != 1f || fontWeightOffset != 0) {
            baseTypography.withCustomization(
                family = displayedFontFamily,
                letterSpacingDeltaSp = fontLetterSpacing,
                sizeScale = fontSizeScale,
                weightOffset = fontWeightOffset,
            )
        } else {
            baseTypography
        }
    }
    val glasmioShapes = remember { GlasmioShapes() }
    val materialShapes = remember(glasmioShapes) {
        Shapes(
            extraSmall = glasmioShapes.extraSmall,
            small = glasmioShapes.small,
            medium = glasmioShapes.medium,
            large = glasmioShapes.large,
            extraLarge = glasmioShapes.extraLarge,
        )
    }
    val baseGlassColors = defaultGlassColors(
        isDark = darkTheme || isMelzoTheme,
        accent = if (isMelzoTheme) MelzoAccent else if (darkTheme) Color.White else Color.Black,
    )
    androidx.compose.runtime.SideEffect {
        com.music.storm.ui.components.GlassTint.accent = stormColorScheme.primary
    }
    val resolvedContainerBase = if (customGlassSurfaceTint != 0) Color(customGlassSurfaceTint) else baseGlassColors.container
    val resolvedContainerAlpha = (baseGlassColors.container.alpha * glassTintStrength.coerceIn(
        AppSettings.MIN_GLASS_TINT_STRENGTH,
        AppSettings.MAX_GLASS_TINT_STRENGTH,
    )).coerceIn(0.08f, 0.92f)
    val glassColors = baseGlassColors.copy(
        container = resolvedContainerBase.copy(alpha = resolvedContainerAlpha),
        content = baseGlassColors.content.copy(alpha = baseGlassColors.content.alpha * textAlpha),
        secondaryContent = baseGlassColors.secondaryContent.copy(alpha = baseGlassColors.secondaryContent.alpha * textAlpha),
    )
    val fallbackBackdrop = remember { emptyBackdrop() }
    GlasmioTheme(
        isDark = darkTheme,
        colorScheme = stormColorScheme,
        typography = stormTypography,
        colors = glassColors,
        appearance = GlassAppearance(
            liquidGlassEnabled = liquidGlass && !reduceDynamicBlur,
            reduceTransparency = reduceDynamicBlur || !liquidGlass,
            glassDiffusion = normalizeGlassDiffusion(glassDiffusion),
            chromaticAberration = normalizeGlassChromaticAberration(glassChromaticAberration),
            refractionStrength = normalizeGlassRefractionStrength(glassRefractionStrength),
            blurStrength = normalizeGlassBlurStrength(glassBlurStrength),
            tintStrength = glassTintStrength.coerceIn(
                AppSettings.MIN_GLASS_TINT_STRENGTH,
                AppSettings.MAX_GLASS_TINT_STRENGTH,
            ),
            customSurfaceTint = if (customGlassSurfaceTint != 0) Color(customGlassSurfaceTint) else Color.Unspecified,
        ),
        dimensions = GlassDimensions(),
        shapes = glasmioShapes,
    ) {
        GlasmioBackdropProvider(fallbackBackdrop) {
            MaterialTheme(
                colorScheme = stormColorScheme,
                typography = stormTypography,
                shapes = materialShapes,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides stormColorScheme.onBackground,
                    LocalMelzoTheme provides isMelzoTheme,
                    content = content,
                )
            }
        }
    }
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}

private fun lerpColorScheme(a: ColorScheme, b: ColorScheme, t: Float): ColorScheme = a.copy(
    primary = lerp(a.primary, b.primary, t),
    onPrimary = lerp(a.onPrimary, b.onPrimary, t),
    primaryContainer = lerp(a.primaryContainer, b.primaryContainer, t),
    onPrimaryContainer = lerp(a.onPrimaryContainer, b.onPrimaryContainer, t),
    secondary = lerp(a.secondary, b.secondary, t),
    onSecondary = lerp(a.onSecondary, b.onSecondary, t),
    secondaryContainer = lerp(a.secondaryContainer, b.secondaryContainer, t),
    onSecondaryContainer = lerp(a.onSecondaryContainer, b.onSecondaryContainer, t),
    tertiary = lerp(a.tertiary, b.tertiary, t),
    onTertiary = lerp(a.onTertiary, b.onTertiary, t),
    background = lerp(a.background, b.background, t),
    onBackground = lerp(a.onBackground, b.onBackground, t),
    surface = lerp(a.surface, b.surface, t),
    onSurface = lerp(a.onSurface, b.onSurface, t),
    surfaceVariant = lerp(a.surfaceVariant, b.surfaceVariant, t),
    onSurfaceVariant = lerp(a.onSurfaceVariant, b.onSurfaceVariant, t),
    surfaceContainerLowest = lerp(a.surfaceContainerLowest, b.surfaceContainerLowest, t),
    surfaceContainerLow = lerp(a.surfaceContainerLow, b.surfaceContainerLow, t),
    surfaceContainer = lerp(a.surfaceContainer, b.surfaceContainer, t),
    surfaceContainerHigh = lerp(a.surfaceContainerHigh, b.surfaceContainerHigh, t),
    surfaceContainerHighest = lerp(a.surfaceContainerHighest, b.surfaceContainerHighest, t),
    outline = lerp(a.outline, b.outline, t),
    outlineVariant = lerp(a.outlineVariant, b.outlineVariant, t),
    inverseSurface = lerp(a.inverseSurface, b.inverseSurface, t),
    inverseOnSurface = lerp(a.inverseOnSurface, b.inverseOnSurface, t),
    error = lerp(a.error, b.error, t),
    onError = lerp(a.onError, b.onError, t),
)

