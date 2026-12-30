package com.music.storm.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.components.backdrop.Backdrop
import com.music.storm.ui.components.backdrop.drawBackdrop
import com.music.storm.ui.components.backdrop.effects.blur
import com.music.storm.ui.components.backdrop.effects.colorControls
import com.music.storm.ui.player.PlayerBackHandler
import com.music.storm.ui.player.additiveChrome
import com.music.storm.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioMenuDragSelection
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.rememberSettledBackdrop
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphMotion
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphSurface
import io.github.neoruaa.glasmio.glass.LiquidMenuShaderPrograms
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
import io.github.neoruaa.glasmio.glass.render.isRuntimeShaderSupported
import io.github.neoruaa.glasmio.glass.render.rememberGlassMaterialContext
import io.github.neoruaa.glasmio.ui.LocalMenuPanelMotion
import io.github.neoruaa.glasmio.ui.MenuDragSelectionContent
import io.github.neoruaa.glasmio.ui.ProvideMenuDragTargets
import io.github.neoruaa.glasmio.ui.menuDragTarget
import io.github.neoruaa.glasmio.ui.menuLongPressGestures
import io.github.neoruaa.glasmio.ui.menuPanelDrag
import io.github.neoruaa.glasmio.ui.rememberMenuDragSelectionLayer
import io.github.neoruaa.glasmio.ui.rememberMenuItemHighlight
import io.github.neoruaa.glasmio.ui.rememberMenuPanelFlex
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The colours of an iOS-style menu panel: aligned 1:1 with Glasmio's
 * iOS 27 glass menu typography and separation contrast.
 */
@Immutable
data class IosMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    /** The rounded fill under the row a finger is on. */
    val pressed: Color,
)

private val DarkMenu = IosMenuColors(
    dark = true,
    fill = Color(0xFF1C1C1E),
    rim = Color.White.copy(alpha = 0.14f),
    label = Color.White,
    secondaryLabel = Color.White.copy(alpha = 0.68f),
    separator = Color.White.copy(alpha = 0.12f),
    pressed = Color.White.copy(alpha = 0.14f),
)

private val PlainDarkMenu = DarkMenu.copy(
    label = Color.White,
    secondaryLabel = Color.White.copy(alpha = 0.70f),
)

private val LightMenu = IosMenuColors(
    dark = false,
    fill = Color(0xFFF6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color(0xFF767680).copy(alpha = 0.12f),
)

private val LocalIosMenuForceDark = compositionLocalOf { false }

/** The panel colours for the theme in force. */
@Composable
fun iosMenuColors(): IosMenuColors {
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val forceDark = LocalIosMenuForceDark.current
    return when {
        !forceDark && MaterialTheme.colorScheme.background.luminance() >= 0.5f -> LightMenu
        plain -> PlainDarkMenu
        else -> DarkMenu
    }
}

/** Glasmio's exact 34dp continuous menu corner radius. */
val IosMenuCornerRadius = 34.dp
val IosMenuShape: Shape = ContinuousRoundedRectangle(IosMenuCornerRadius)
private val QuickActionShape: Shape = ContinuousRoundedRectangle(IosMenuCornerRadius - 10.dp)
private val MenuRowHighlightShape: Shape = Capsule()

/** Wide enough for "Downloading 68%" and custom Nerd Fonts on a single clean line. */
val IosMenuWidth = 264.dp

/** Process-wide shared Glasmio drag-selection controller for [IosMenuPopover] hold-to-slide. */
internal val SharedIosMenuDrag = GlasmioMenuDragSelection()

internal fun installIosMenuDragSink() {
    if (MenuAnchor.dragSink != null) return
    MenuAnchor.dragSink = object : MenuDragSink {
        override fun acquire(token: Any, originScreen: Offset): Boolean =
            SharedIosMenuDrag.acquire(token, originScreen)
        override fun move(token: Any, screenPosition: Offset) =
            SharedIosMenuDrag.move(token, screenPosition)
        override fun finish(token: Any, screenPosition: Offset?) =
            SharedIosMenuDrag.finish(token, screenPosition)
    }
}

/** Process-wide cached AGSL shader programs & C++ CASDF warm-up for zero-jank Liquid Menu opens. */
internal object SharedLiquidMenuShaders {
    val programs: LiquidMenuShaderPrograms? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isRuntimeShaderSupported()) {
            LiquidMenuShaderPrograms()
        } else {
            null
        }
    }
}

/**
 * Shadow, slab and rim — used by [HeldContextMenu] and legacy call sites.
 * Upgraded to Glasmio's 34dp continuous corner silhouette.
 */
@Composable
fun Modifier.iosMenuPanel(
    colors: IosMenuColors = iosMenuColors(),
    translucent: Boolean = false,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    fillOverride: Color? = null,
    rimOverride: Color? = null,
    castsShadow: Boolean = true,
    shape: Shape = IosMenuShape,
): Modifier {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val blurs = translucent && !reduceDynamicBlur
    val backdropFrost = blurs && backdrop != null && isGlassSupported()
    val hazeFrost = blurs && !backdropFrost && hazeState != null
    val fill = fillOverride ?: if (backdropFrost || hazeFrost) {
        colors.fill.copy(alpha = if (!colors.dark) 0.72f else if (plain) 0.80f else 0.60f)
    } else {
        colors.fill
    }
    val shadowed = if (castsShadow) iosMenuShadow(shape) else this
    val surface = if (hazeFrost) {
        val style = remember(colors, fill) { menuFrost(colors.fill, alpha = fill.alpha) }
        shadowed.clip(shape).optimizedHazeEffect(state = hazeState, style = style)
    } else if (backdropFrost) {
        shadowed.menuBackdropFrost(backdrop, shape, fill)
    } else {
        shadowed.clip(shape).background(fill)
    }
    return surface
        .clip(shape)
        .border(0.5.dp, rimOverride ?: colors.rim, shape)
}

/** The shadow the menu panel casts. */
fun Modifier.iosMenuShadow(shape: Shape = IosMenuShape): Modifier = shadow(
    elevation = 24.dp,
    shape = shape,
    ambientColor = Color.Black.copy(alpha = 0.30f),
    spotColor = Color.Black.copy(alpha = 0.30f),
)

/**
 * The menu panel's frost drawn from a recorded [backdrop], in [shape] under
 * [fill] — shared with the player's drawers and popups.
 */
fun Modifier.menuBackdropFrost(backdrop: Backdrop, shape: Shape, fill: Color): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        val blurMul = GlobalGlassBlur.factor.coerceIn(0.25f, 2.0f)
        colorControls(saturation = 1.8f)
        blur((MENU_BLUR * blurMul).toPx() * MENU_BACKDROP_SCALE)
    },
    highlight = null,
    shadow = null,
    onDrawSurface = { drawRect(fill) },
    backdropScale = MENU_BACKDROP_SCALE,
)

private val MENU_BLUR = 24.dp
private const val MENU_BACKDROP_SCALE = 0.25f

/** Glasmio's 20dp separator between menu groups. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(20.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.separator),
        )
    }
}

/** Glasmio cascading-menu style quick action header row (24dp continuous pills). */
@Composable
fun IosMenuQuickActions(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** One tile of [IosMenuQuickActions] wired into Glasmio's continuous drag-scrub highlight. */
@Composable
fun RowScope.IosMenuQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val highlight = rememberMenuItemHighlight()
    val color = if (enabled) colors.label else colors.secondaryLabel
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(QuickActionShape)
            .menuDragTarget(
                enabled = enabled,
                onClick = onClick,
                shape = QuickActionShape,
                pressProgress = { highlight.pressProgress },
            )
            .then(if (enabled) highlight.gestureModifier else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: color,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * One line of a Glasmio 3-dot menu: 44dp min height, Capsule() hover/press pill
 * synchronized with Glasmio's continuous MenuDragTargets scrubbing highlight.
 */
@Composable
fun IosMenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    labelColor: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = iosMenuColors()
    val highlight = rememberMenuItemHighlight()
    val alpha = if (enabled) 1f else 0.4f
    val foreground = labelColor ?: colors.label
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MenuRowHighlightShape)
            .then(
                if (onClick != null) {
                    Modifier
                        .menuDragTarget(
                            enabled = enabled,
                            onClick = onClick,
                            shape = MenuRowHighlightShape,
                            pressProgress = { highlight.pressProgress },
                        )
                        .then(if (enabled) highlight.gestureModifier else Modifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = enabled,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: foreground).let { it.copy(alpha = it.alpha * alpha) },
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = foreground.alpha * alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (value != null) 15.5.sp else 16.sp,
                    lineHeight = 20.sp,
                ),
                maxLines = if (value != null) 1 else 2,
                softWrap = value == null,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = (valueColor ?: colors.secondaryLabel).let { it.copy(alpha = it.alpha * alpha) },
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
        trailing?.invoke()
    }
}

/**
 * 1:1 Glasmio iOS 27 3-dot liquid-glass menu popover.
 *
 * Replaces Storm's old circle-to-rounded-square animation with Glasmio's full
 * V2 liquid morph engine:
 * - C++ CASDF 2-lobe smooth-union contour (`libglasmio_liquid_menu_sdf.so`)
 * - AGSL `LiquidMenuPortalShader` refraction + `NavigationGlassMaterial.RegularMedium`
 * - Glasmio's independent damped springs (Eject, Absorb, Kick, Blur, Lens, Smoothing, Recoil)
 * - 34dp continuous corners (`ContinuousRoundedRectangle(34.dp)`) with 10dp inset
 * - `MenuPanelMotion` interactive drag flex + `MenuDragTargets` continuous sliding capsule highlight
 */
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop? = null,
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState? = null,
    forceDark: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf<Pair<T, Rect?>?>(null) }
    val requested = item?.let { it to anchor }
    if (requested != null && requested.first != last?.first) {
        SideEffect { last = requested }
    }
    val shown = requested ?: last ?: return
    val (menuItem, menuAnchor) = shown
    val open = item != null

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val glasmioBackdrop = LocalBlurBackdrop.current
    val baseGlassColors = LocalGlassColors.current
    val baseGlassAppearance = LocalGlassAppearance.current
    val glassTintStrength by AppSettings.glassTintStrength.collectAsStateWithLifecycle()
    val effectiveDark = forceDark || (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    // 1:1 Glasmio Liquid Menu glass appearance, inheriting Storm's glass tuning settings.
    val glassAppearance = baseGlassAppearance
    val glassColors = remember(baseGlassColors, effectiveDark, glassTintStrength) {
        val base = if (effectiveDark == baseGlassColors.isDark) {
            baseGlassColors
        } else {
            defaultGlassColors(
                isDark = effectiveDark,
                accent = if (effectiveDark) Color.White else Color.Black,
            )
        }
        val baseAlpha = if (effectiveDark) 0.54f else 0.64f
        val scaledAlpha = (baseAlpha * glassTintStrength.coerceIn(
            AppSettings.MIN_GLASS_TINT_STRENGTH,
            AppSettings.MAX_GLASS_TINT_STRENGTH,
        )).coerceIn(0.08f, 0.92f)
        base.copy(
            container = (if (effectiveDark) Color(0xFF1C1C1E) else Color(0xFFF8F8FA)).copy(alpha = scaledAlpha),
        )
    }

    val liquidMotion = remember { LiquidMenuMorphMotion() }
    val menuDrag = SharedIosMenuDrag
    SideEffect { installIosMenuDragSink() }
    val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }
    val scrimAlpha = remember { Animatable(0f) }
    // 0f = resting 3-dot icon crisp & visible, 1f = fully blurred out while menu is open.
    val anchorHideProgress = remember { Animatable(0f) }

    var overlayOffsetInWindow by remember { mutableStateOf(Offset.Zero) }
    var overlayScreenOrigin by remember { mutableStateOf<Offset?>(null) }
    var panelTargetInOverlay by remember { mutableStateOf<Rect?>(null) }
    var panelSourceInOverlay by remember { mutableStateOf<Rect?>(null) }
    var panelOpensAbove by remember { mutableStateOf(false) }
    var measuredPanelHeight by remember { mutableStateOf<Int?>(null) }

    // Keep morphingBounds alive across the entire close blur-fade-in (keyed ONLY on menuAnchor, never open!).
    DisposableEffect(menuAnchor) {
        if (menuAnchor != null) {
            MenuAnchor.morphingBounds = menuAnchor
        }
        onDispose {
            if (MenuAnchor.morphingBounds == menuAnchor) {
                MenuAnchor.morphingBounds = null
                MenuAnchor.morphProgress = 0f
            }
        }
    }

    LaunchedEffect(menuAnchor) {
        snapshotFlow { anchorHideProgress.value.coerceIn(0f, 1f) }.collect { hide ->
            if (MenuAnchor.morphingBounds == menuAnchor) {
                MenuAnchor.morphProgress = hide
            }
        }
    }

    LaunchedEffect(open, reduceMotion) {
        if (open) {
            if (menuAnchor != null) MenuAnchor.morphingBounds = menuAnchor
            val tick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(tick)

            if (reduceMotion) {
                coroutineScope {
                    launch { scrimAlpha.animateTo(1f, tween(durationMillis = 120, easing = LinearEasing)) }
                    launch { anchorHideProgress.animateTo(1f, tween(durationMillis = 120, easing = LinearEasing)) }
                }
            } else {
                val (origin, targetLocal, sourceLocal) = snapshotFlow {
                    val o = overlayScreenOrigin
                    val t = panelTargetInOverlay
                    val s = panelSourceInOverlay
                    if (o != null && t != null && s != null && !t.isEmpty && !s.isEmpty) {
                        Triple(o, t, s)
                    } else null
                }.first { it != null }!!

                val targetScreen = targetLocal.translate(origin)
                val sourceScreen = sourceLocal.translate(origin)
                if (!liquidMotion.initialized) {
                    liquidMotion.initialize(
                        source = sourceScreen,
                        target = targetScreen,
                        targetRadius = with(density) { IosMenuCornerRadius.toPx() },
                        density = density.density,
                        through = sourceScreen,
                    )
                } else {
                    liquidMotion.updateTarget(targetScreen, with(density) { IosMenuCornerRadius.toPx() })
                }
                liquidMotion.setOpeningDirection(panelOpensAbove)
                coroutineScope {
                    launch { scrimAlpha.animateTo(1f, tween(140)) }
                    launch { anchorHideProgress.animateTo(1f, tween(190, easing = FastOutSlowInEasing)) }
                    liquidMotion.animateTo(true)
                }
            }
        } else {
            if (reduceMotion) {
                coroutineScope {
                    launch { scrimAlpha.animateTo(0f, tween(durationMillis = 120, easing = LinearEasing)) }
                    launch { anchorHideProgress.animateTo(0f, tween(durationMillis = 140, easing = LinearEasing)) }
                }
            } else if (liquidMotion.initialized) {
                // Shrink straight back to the anchor center without forming a lingering glass circle;
                // hold the original ⋮/⋯ icon hidden while the panel is still large, then smoothly blur-fade it back in.
                val origin = overlayScreenOrigin
                val sourceLocal = panelSourceInOverlay
                if (origin != null && sourceLocal != null && !sourceLocal.isEmpty) {
                    liquidMotion.updateClosingPoint(sourceLocal.translate(origin).center)
                }
                liquidMotion.setOpeningDirection(panelOpensAbove)
                coroutineScope {
                    launch { scrimAlpha.animateTo(0f, tween(240)) }
                    launch {
                        delay(120L)
                        anchorHideProgress.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
                    }
                    liquidMotion.animateTo(false)
                }
            } else {
                scrimAlpha.snapTo(0f)
                anchorHideProgress.snapTo(0f)
            }
            if (MenuAnchor.morphingBounds == menuAnchor) {
                MenuAnchor.morphingBounds = null
                MenuAnchor.morphProgress = 0f
            }
            measuredPanelHeight = null
            panelTargetInOverlay = null
            last = null
        }
    }

    // Keep target synced if menu content resizes while open (e.g., async album/artist links).
    LaunchedEffect(open, reduceMotion) {
        if (open && !reduceMotion) {
            snapshotFlow {
                val o = overlayScreenOrigin
                val t = panelTargetInOverlay
                if (o != null && t != null && !t.isEmpty) t.translate(o) else null
            }.collect { targetScreen ->
                if (targetScreen != null && liquidMotion.initialized) {
                    liquidMotion.animateToTarget(targetScreen, with(density) { IosMenuCornerRadius.toPx() })
                }
            }
        }
    }

    PlayerBackHandler(enabled = open, onBack = onDismiss)

    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    // Keep player icons & artwork completely crisp without a greying scrim behind the popover.
    val scrim = Color.Transparent
    val insets = WindowInsets.safeDrawing

    CompositionLocalProvider(
        LocalIosMenuForceDark provides effectiveDark,
        LocalGlassColors provides glassColors,
        LocalGlassAppearance provides glassAppearance,
        LocalOverscrollFactory provides null,
    ) {
        // Freeze the backdrop snapshot once the menu opens so scrolling inside the
        // 3-dot menu or a 60fps Video Canvas behind it never re-runs the multi-pass
        // mip pyramid & refraction shaders on every frame.
        val menuView = LocalView.current
        val settledMenuBackdrop = rememberSettledBackdrop(
            backdrop = glasmioBackdrop,
            sourceView = menuView,
            isSettled = { !open },
        )
        val materialContext = rememberGlassMaterialContext(sampleBackdrop = false)
        val retainedContent = remember {
            androidx.compose.runtime.movableContentOf { current: T ->
                content(current)
            }
        }

    ProvideMenuDragTargets(
        drag = menuDrag,
        isReady = {
            open && (reduceMotion || (liquidMotion.initialized && liquidMotion.frame.contentProgress >= 0.45f))
        },
    ) {
        val panelMotion = LocalMenuPanelMotion.current
        val panelFlex = panelMotion?.let {
            rememberMenuPanelFlex(
                motion = it,
                opensAbove = panelOpensAbove,
                isReady = { open && (reduceMotion || (liquidMotion.initialized && liquidMotion.frame.contentProgress >= 0.45f)) },
            )
        }
        val selectionLayer = rememberMenuDragSelectionLayer {
            val origin = overlayScreenOrigin
            val target = panelTargetInOverlay
            if (origin != null && target != null) target.topLeft + origin else null
        }

        Layout(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    overlayOffsetInWindow = coords.positionInWindow()
                    overlayScreenOrigin = coords.localToScreen(Offset.Zero)
                }
                .menuLongPressGestures()
                .containSheetGestures(),
            content = {
                // 0: Dismiss scrim
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = scrimAlpha.value.coerceIn(0f, 1f) }
                        .background(scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = open,
                            onClick = onDismiss,
                        ),
                )
                // 1: Glasmio 1:1 LiquidMenuMorphSurface (single content instance via movableContentOf)
                val panelModifier = Modifier
                    .pointerInput(Unit) {}
                    .then(if (panelMotion != null && !reduceMotion) Modifier.menuPanelDrag(panelMotion) else Modifier)
                    .onGloballyPositioned { coords ->
                        val origin = coords.localToScreen(Offset.Zero)
                        panelFlex?.bounds = Rect(origin, Size(coords.size.width.toFloat(), coords.size.height.toFloat()))
                    }

                Box(modifier = panelModifier) {
                    val menuRows: @Composable () -> Unit = {
                        MenuDragSelectionContent(selectionLayer) {
                            Column {
                                retainedContent(menuItem)
                            }
                        }
                    }

                    if (reduceMotion) {
                        Column(
                            Modifier
                                .graphicsLayer { alpha = scrimAlpha.value.coerceIn(0f, 1f) }
                                .navigationGlassBackground(
                                    backdrop = settledMenuBackdrop,
                                    shape = { IosMenuShape },
                                    containerColor = glassColors.container,
                                    navigationMaterial = true,
                                    innerShadows = null,
                                    isDark = glassColors.isDark,
                                    materialContext = materialContext,
                                    blurRadius = NavigationGlassMaterial.RegularMedium.frostRadius,
                                    appearance = glassAppearance,
                                    material = NavigationGlassMaterial.RegularMedium,
                                )
                                .clip(IosMenuShape)
                                .padding(10.dp)
                                .then(selectionLayer?.modifier ?: Modifier),
                        ) {
                            menuRows()
                        }
                    } else if (liquidMotion.initialized && overlayScreenOrigin != null && panelTargetInOverlay != null) {
                        val panelScreenOrigin = panelTargetInOverlay!!.topLeft + overlayScreenOrigin!!
                        LiquidMenuMorphSurface(
                            motion = liquidMotion,
                            screenOrigin = panelScreenOrigin,
                            backdrop = settledMenuBackdrop,
                            exportChildBackdrop = false,
                            sourcePortal = null,
                            shaderPrograms = SharedLiquidMenuShaders.programs,
                            menuScale = { 1f },
                            transformOrigin = TransformOrigin(1f, if (panelOpensAbove) 1f else 0f),
                            highlight = interactiveHighlight,
                            sourceHasGlassBackground = false,
                            sourceMaterial = NavigationGlassMaterial.Clear,
                            materialContext = materialContext,
                            contentModifier = selectionLayer?.modifier ?: Modifier,
                            panelTransform = panelFlex?.let { flex ->
                                { flex.applyTo(this, liquidMotion.frame.contentProgress) }
                            },
                            content = { _ -> menuRows() },
                        )
                    } else {
                        // Invisible 1-frame measurement host before LiquidMenuMorphSurface initializes.
                        Column(
                            Modifier
                                .graphicsLayer { alpha = 0f }
                                .clip(IosMenuShape)
                                .padding(10.dp),
                        ) {
                            menuRows()
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val margin = 12.dp.roundToPx()
            val top = insets.getTop(this) + 8.dp.roundToPx()
            val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()

            val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
            val panelWidth = IosMenuWidth.roundToPx().coerceAtMost((width - margin * 2).coerceAtLeast(1))
            val maxPanelHeight = minOf((bottom - top).coerceAtLeast(1), 380.dp.roundToPx())

            val lockedHeight = if (!reduceMotion && liquidMotion.initialized) measuredPanelHeight else null
            val menuPlaceable = measurables[1].measure(
                if (lockedHeight != null) {
                    Constraints.fixed(panelWidth, lockedHeight.coerceIn(1, maxPanelHeight))
                } else {
                    Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = maxPanelHeight)
                },
            )
            val panelW = menuPlaceable.width
            val panelH = menuPlaceable.height
            if (lockedHeight == null && panelH > 0 && measuredPanelHeight != panelH) {
                measuredPanelHeight = panelH
            }

            val anchorBounds = menuAnchor?.translate(-overlayOffsetInWindow)
            val right = anchorBounds?.right?.roundToInt() ?: (width - margin)
            val panelX = (right - panelW)
                .coerceIn(margin, (width - margin - panelW).coerceAtLeast(margin))
            val lowest = (bottom - panelH).coerceAtLeast(top)
            val opensAboveNow = anchorBounds != null && anchorBounds.center.y >= height / 2f
            val panelY = if (anchorBounds != null) {
                if (!opensAboveNow) {
                    (anchorBounds.bottom.roundToInt() + 6.dp.roundToPx()).coerceIn(top, lowest)
                } else {
                    (anchorBounds.top.roundToInt() - panelH - 6.dp.roundToPx()).coerceIn(top, lowest)
                }
            } else {
                lowest
            }

            val targetRect = Rect(
                left = panelX.toFloat(),
                top = panelY.toFloat(),
                right = (panelX + panelW).toFloat(),
                bottom = (panelY + panelH).toFloat(),
            )
            val defaultCircleSize = 44.dp.toPx()
            val sourceRect = if (anchorBounds != null && !anchorBounds.isEmpty) {
                val side = maxOf(anchorBounds.width, anchorBounds.height).coerceAtLeast(36.dp.toPx())
                Rect(
                    left = anchorBounds.center.x - side / 2f,
                    top = anchorBounds.center.y - side / 2f,
                    right = anchorBounds.center.x + side / 2f,
                    bottom = anchorBounds.center.y + side / 2f,
                )
            } else {
                val cx = targetRect.right - defaultCircleSize / 2f
                val cy = if (opensAboveNow) targetRect.bottom - defaultCircleSize / 2f else targetRect.top + defaultCircleSize / 2f
                Rect(cx - defaultCircleSize / 2f, cy - defaultCircleSize / 2f, cx + defaultCircleSize / 2f, cy + defaultCircleSize / 2f)
            }

            if (panelTargetInOverlay != targetRect) panelTargetInOverlay = targetRect
            if (panelSourceInOverlay != sourceRect) panelSourceInOverlay = sourceRect
            if (panelOpensAbove != opensAboveNow) panelOpensAbove = opensAboveNow

            layout(width, height) {
                scrimPlaceable.place(0, 0)
                menuPlaceable.place(panelX, panelY)
            }
        }
    }
    }
}

/**
 * Crash-safe Compose [RenderEffect] blur for API 31+ transitions.
 */
internal fun safeBlurRenderEffect(radiusPx: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    if (!radiusPx.isFinite() || radiusPx < 0.5f) return null
    return runCatching {
        AndroidRenderEffect.createBlurEffect(
            radiusPx,
            radiusPx,
            Shader.TileMode.DECAL,
        ).asComposeRenderEffect()
    }.getOrNull()
}
