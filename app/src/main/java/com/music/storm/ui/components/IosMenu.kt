package com.music.storm.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.platform.LocalView
import com.music.storm.ui.player.PlayerBackHandler
import com.music.storm.ui.player.additiveChrome
import com.music.storm.ui.utils.containSheetGestures
import com.music.storm.ui.components.backdrop.Backdrop
import com.music.storm.ui.components.backdrop.drawBackdrop
import com.music.storm.ui.components.backdrop.effects.blur
import com.music.storm.ui.components.backdrop.effects.colorControls
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.components.backdrop.backdrops.SnapshotBackdrop
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * The colours of an iOS-style menu panel: a charcoal or frost slab with its
 * own label greys, rather than the theme's surface roles — the panel floats
 * over artwork as often as over a page, and the theme's containers were tuned
 * for neither.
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
    rim = Color.White.copy(alpha = 0.10f),
    // Below full strength for [additiveChrome], which both panels draw their
    // rows through here: solid white would stay solid white under it.
    label = Color.White.copy(alpha = 0.75f),
    secondaryLabel = Color.White.copy(alpha = 0.60f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

/** [DarkMenu] with "Disable blend effects" on: the rows laid over the frost at full strength again. */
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
    pressed = Color.Black.copy(alpha = 0.07f),
)

/** The panel colours for the theme in force. */
@Composable
fun iosMenuColors(): IosMenuColors {
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    return when {
        MaterialTheme.colorScheme.background.luminance() >= 0.5f -> LightMenu
        plain -> PlainDarkMenu
        else -> DarkMenu
    }
}

/** The panel's silhouette: a large, continuously curved corner. */
val IosMenuShape: Shape = RoundedCornerShape(30.dp).continuous()

/** [IosMenuShape]'s plain rounded-rect twin, for a shadow drawn while it scales. */
private val IosMenuShadowShape: Shape = RoundedCornerShape(30.dp)

/** Wide enough for "Remove from listening history" on one line or two. */
val IosMenuWidth = 256.dp

/**
 * Shadow, slab and rim — the menu's material, without its contents.
 *
 * [translucent] lets what is behind show through the slab, as iOS menus do.
 * Something behind has to be blurred for that to read as frost rather than as
 * a page seen through tinted glass, so it is only translucent when it can blur
 * what is under it, under the slab only and for as long as the panel is up:
 * [backdrop] — the player recorded live, blurred with the page's hue drawn up —
 * or else [hazeState], the page's own haze, which every page is a source of.
 *
 * "Reduce dynamic blur" turns the frost off and the slab opaque: an unblurred
 * page seen through it is exactly what the frost was there to prevent.
 */
@Composable
fun Modifier.iosMenuPanel(
    colors: IosMenuColors = iosMenuColors(),
    translucent: Boolean = false,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    /** Paints the slab in this instead, as the held-item menu does to match its item's plate. */
    fillOverride: Color? = null,
    rimOverride: Color? = null,
    /** False where the caller casts [iosMenuShadow] itself, apart from the panel. */
    castsShadow: Boolean = true,
    /** Custom shape override, used by [IosMenuPopover] during circle-to-square morphing. */
    shape: Shape = IosMenuShape,
): Modifier {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val blurs = translucent && !reduceDynamicBlur
    val backdropFrost = blurs && backdrop != null && isGlassSupported()
    val hazeFrost = blurs && !backdropFrost && hazeState != null
    val fill = fillOverride ?: if (backdropFrost || hazeFrost) {
        // Thinner on a dark panel while its rows are blended, which takes them
        // further into the colour behind; plain rows want the denser slab back.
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
 * [fill] — the panel's own, and the player's drawers' and popups', so the two
 * are one material (see [com.music.storm.ui.player.PlayerFrost]).
 */
fun Modifier.menuBackdropFrost(backdrop: Backdrop, shape: Shape, fill: Color): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        // iOS menus carry the page's hue through more strongly than the page
        // has it.
        colorControls(saturation = 1.8f)
        blur(MENU_BLUR.toPx() * MENU_BACKDROP_SCALE)
    },
    highlight = null,
    shadow = null,
    onDrawSurface = { drawRect(fill) },
    // Sampled small: the blur hides the upscale, and the effect then runs over
    // a fraction of the pixels.
    backdropScale = MENU_BACKDROP_SCALE,
)

private val MENU_BLUR = 24.dp
private const val MENU_BACKDROP_SCALE = 0.25f

/** The longest a menu waits for its frost's still before growing without it. */
private const val STILL_WAIT_MS = 150L

/** The break between groups: a hairline inset from the panel's edges, with air either side. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(17.dp)
            .padding(horizontal = 18.dp),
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

/** The tiles across the top of a menu: the actions reached for most, side by side. */
@Composable
fun IosMenuQuickActions(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** One tile of [IosMenuQuickActions]: the glyph over a short label. */
@Composable
fun RowScope.IosMenuQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val color = if (enabled) colors.label else colors.secondaryLabel
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: color,
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.height(6.dp))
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
 * One line of an iOS-style menu: the glyph leading in a fixed column, so the
 * labels line up whether a row has one or not, then the label with an
 * optional dimmer line under it, and an optional value at the far end.
 *
 * Pressing paints a rounded fill under the row rather than a ripple, the way
 * the panel's own platform does it.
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    val foreground = labelColor ?: colors.label
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: foreground).let { it.copy(alpha = it.alpha * alpha) },
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = foreground.alpha * alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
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
 * A menu hung off a button rather than lifted out of a list — every ⋮ and ⋯ in
 * the app opens its menu this way. The iOS panel lines its trailing edge up
 * with [anchor]'s and grows out of the corner nearest the button: for one in
 * the lower half of the screen, as the player's ⋯ is, it settles at the bottom
 * and grows from its bottom corner; for one higher up, a row's ⋮ near the top
 * of a list, it hangs down from the button's top and grows from its top
 * corner. With no anchor it takes the bottom end.
 *
 * Drawn in place, over whatever it is composed on top of — the player puts it
 * inside its own sheet, so [backdrop], the player recorded live, can be
 * blurred under the panel; over a page, [hazeState] is the page's haze and
 * does the same (see [iosMenuPanel]). Both of the app's accessibility
 * switches hold: "Reduce animation" (or the system's animator scale at zero)
 * makes the growth a short fade, and "Reduce dynamic blur" an opaque slab.
 *
 * [item] is non-null while the menu is wanted. The last one is kept so the
 * panel can play its way out after the caller has already let go of it, the
 * same arrangement [HeldContextMenu] uses.
 */
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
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
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val progress = remember { Animatable(0f) }

    // Hide the static ⋯ circle button while this popover morphs its shape out of it and back.
    DisposableEffect(menuAnchor, open) {
        if (open && menuAnchor != null) {
            MenuAnchor.morphingBounds = menuAnchor
        }
        onDispose {
            if (MenuAnchor.morphingBounds == menuAnchor) {
                MenuAnchor.morphingBounds = null
            }
        }
    }

    LaunchedEffect(open) {
        if (open) {
            if (menuAnchor != null) MenuAnchor.morphingBounds = menuAnchor
            val tick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(tick)
            if (progress.value == 0f) {
                withFrameNanos { }
                withFrameNanos { }
                (backdrop as? SnapshotBackdrop)?.takeIf {
                    isGlassSupported() && !AppSettings.reduceDynamicBlur.value
                }?.let { still ->
                    withTimeoutOrNull(STILL_WAIT_MS) { snapshotFlow { still.hasStill }.first { it } }
                }
            }
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 120, easing = LinearEasing)
                } else {
                    // Crisp spring that lets the eye follow the circle morph into the rounded square.
                    spring(dampingRatio = 0.80f, stiffness = 400f)
                },
            )
        } else {
            progress.animateTo(
                0f,
                if (reduceMotion) {
                    tween(durationMillis = 100, easing = FastOutSlowInEasing)
                } else {
                    tween(durationMillis = 220, easing = FastOutSlowInEasing)
                },
            )
            if (MenuAnchor.morphingBounds == menuAnchor) {
                MenuAnchor.morphingBounds = null
            }
            last = null
        }
    }

    // Not a plain BackHandler: inside the player's sheet that loses to the
    // sheet's own dismiss, and back would take the player down under the menu.
    PlayerBackHandler(enabled = open, onBack = onDismiss)

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val scrim = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val insets = WindowInsets.safeDrawing
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    // Live corner radius (px) for the morphing circle -> rounded-square shape.
    val morphCornerPx = remember { mutableFloatStateOf(0f) }
    val morphShape = remember { DynamicRoundedRectShape { morphCornerPx.floatValue } }
    val contentClipRect = remember { mutableStateOf(Rect.Zero) }
    val contentClipShape = remember {
        DynamicClipWindowShape(
            rect = { contentClipRect.value },
            cornerPx = { morphCornerPx.floatValue },
        )
    }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            // Nothing under the menu moves while it is up: a drag that the
            // rows didn't take would otherwise reach the sheet the player is
            // in and pull the whole player down. Taps still go through.
            .containSheetGestures(),
        content = {
            // 0: Scrim
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = open,
                        onClick = onDismiss,
                    ),
            )
            // 1: Morphing shadow plate matching the exact circle -> rounded-square silhouette
            Box(
                Modifier
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .iosMenuShadow(morphShape),
            )
            // 2: Morphing container surface (circle button frost -> rounded-square menu slab)
            Box(
                Modifier
                    .pointerInput(Unit) {}
                    .iosMenuPanel(
                        translucent = true,
                        backdrop = backdrop,
                        hazeState = hazeState,
                        castsShadow = false,
                        shape = morphShape,
                    ),
            )
            // 3: Original ⋯ dots icon inside the circle, blur-fading out on open and back in on close
            Box(
                modifier = Modifier.graphicsLayer {
                    val clamped = progress.value.coerceIn(0f, 1f)
                    val fadeOut = (clamped / 0.28f).coerceIn(0f, 1f)
                    val dotsAlpha = 1f - fadeOut
                    alpha = if (reduceMotion || menuAnchor == null) 0f else dotsAlpha
                    val s = lerp(1f, 0.72f, fadeOut)
                    scaleX = s
                    scaleY = s
                    renderEffect = if (!reduceMotion && !reduceDynamicBlur && dotsAlpha > 0.01f) {
                        safeBlurRenderEffect(fadeOut * 8.dp.toPx())
                    } else {
                        null
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
            // 4: Full-size menu rows blur-fading in & out cleanly inside the morphing rounded-square boundary
            Box(
                modifier = Modifier.graphicsLayer {
                    val clamped = progress.value.coerceIn(0f, 1f)
                    val contentT = if (reduceMotion) {
                        clamped
                    } else {
                        ((clamped - 0.14f) / 0.44f).coerceIn(0f, 1f)
                    }
                    alpha = contentT
                    renderEffect = if (!reduceMotion && !reduceDynamicBlur && contentT in 0.01f..0.995f) {
                        safeBlurRenderEffect((1f - contentT) * 14.dp.toPx())
                    } else {
                        null
                    }
                    shape = contentClipShape
                    clip = true
                    compositingStrategy = CompositingStrategy.Offscreen
                },
                propagateMinConstraints = true,
            ) {
                Column(
                    Modifier
                        .then(
                            if (dark && !plain) {
                                Modifier.additiveChrome(true)
                            } else {
                                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            },
                        )
                        .padding(vertical = 8.dp),
                ) {
                    content(menuItem)
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 14.dp.roundToPx()
        val top = insets.getTop(this) + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()

        val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        val panelWidth = IosMenuWidth.roundToPx().coerceAtMost(width - margin * 2)
        val maxPanelHeight = minOf((bottom - top).coerceAtLeast(0), 340.dp.roundToPx())
        // Measure the menu rows once at their true full size so text never squishes or wraps.
        val menuContent = measurables[4].measure(
            Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = maxPanelHeight),
        )
        val panelW = menuContent.width
        val panelH = menuContent.height

        val anchorBounds = menuAnchor?.translate(-overlayOffset)
        val right = anchorBounds?.right?.roundToInt() ?: (width - margin)
        val panelX = (right - panelW)
            .coerceIn(margin, (width - margin - panelW).coerceAtLeast(margin))
        val lowest = (bottom - panelH).coerceAtLeast(top)
        val hangsDown = anchorBounds != null && anchorBounds.center.y < height / 2f
        val panelY = if (anchorBounds != null) {
            if (hangsDown) {
                anchorBounds.top.roundToInt().coerceIn(top, lowest)
            } else {
                (anchorBounds.center.y.roundToInt() - panelH / 2).coerceIn(top, lowest)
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
        // Start from a true square bounding box around the ⋯ button so 50% radius = exact circle.
        val defaultCircleSize = 40.dp.toPx()
        val sourceRect = if (anchorBounds != null) {
            val side = maxOf(anchorBounds.width, anchorBounds.height).coerceAtLeast(34.dp.toPx())
            Rect(
                left = anchorBounds.center.x - side / 2f,
                top = anchorBounds.center.y - side / 2f,
                right = anchorBounds.center.x + side / 2f,
                bottom = anchorBounds.center.y + side / 2f,
            )
        } else {
            val cx = targetRect.right - defaultCircleSize / 2f
            val cy = if (hangsDown) targetRect.top + defaultCircleSize / 2f else targetRect.bottom - defaultCircleSize / 2f
            Rect(cx - defaultCircleSize / 2f, cy - defaultCircleSize / 2f, cx + defaultCircleSize / 2f, cy + defaultCircleSize / 2f)
        }

        val p = if (reduceMotion) 1f else progress.value
        val clampedP = p.coerceIn(0f, 1f)

        val curLeft = lerp(sourceRect.left, targetRect.left, p)
        val curTop = lerp(sourceRect.top, targetRect.top, p)
        val curRight = lerp(sourceRect.right, targetRect.right, p)
        val curBottom = lerp(sourceRect.bottom, targetRect.bottom, p)
        val curW = (curRight - curLeft).roundToInt().coerceAtLeast(1)
        val curH = (curBottom - curTop).roundToInt().coerceAtLeast(1)
        val curX = curLeft.roundToInt()
        val curY = curTop.roundToInt()

        // True Circle -> Squircle -> Rounded Square corner radius morph.
        val circleRadiusPx = minOf(curW, curH) / 2f
        val squareRadiusPx = 22.dp.toPx()
        val shapeT = clampedP * clampedP * (3f - 2f * clampedP)
        val cornerPx = lerp(circleRadiusPx, squareRadiusPx, shapeT)
            .coerceIn(minOf(squareRadiusPx, circleRadiusPx), circleRadiusPx)
        morphCornerPx.floatValue = cornerPx

        val shadowPlate = measurables[1].measure(Constraints.fixed(curW, curH))
        val morphSurface = measurables[2].measure(Constraints.fixed(curW, curH))
        val dotsSide = sourceRect.width.roundToInt().coerceAtLeast(1)
        val dotsPlaceable = measurables[3].measure(Constraints.fixed(dotsSide, dotsSide))

        // Align the full-size rows to the morphing container's growing edge and clip to the exact morph shape.
        val contentX = curX + curW - panelW
        val contentY = if (hangsDown) {
            curY
        } else {
            curY + (curH - panelH) / 2
        }
        contentClipRect.value = Rect(
            left = (curX - contentX).toFloat(),
            top = (curY - contentY).toFloat(),
            right = (curX + curW - contentX).toFloat(),
            bottom = (curY + curH - contentY).toFloat(),
        )

        val dotsX = (curLeft + curW / 2f - dotsSide / 2f).roundToInt()
        val dotsY = (curTop + curH / 2f - dotsSide / 2f).roundToInt()

        layout(width, height) {
            scrimPlaceable.place(0, 0)
            shadowPlate.place(curX, curY)
            morphSurface.place(curX, curY)
            dotsPlaceable.place(dotsX, dotsY)
            menuContent.place(contentX, contentY)
        }
    }
}

private class DynamicRoundedRectShape(
    private val cornerPx: () -> Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = cornerPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
        return Outline.Rounded(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)),
        )
    }
}

private class DynamicClipWindowShape(
    private val rect: () -> Rect,
    private val cornerPx: () -> Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val box = rect()
        val w = box.width.coerceAtLeast(1f)
        val h = box.height.coerceAtLeast(1f)
        val r = cornerPx().coerceIn(0f, minOf(w, h) / 2f)
        return Outline.Rounded(
            RoundRect(box.left, box.top, box.left + w, box.top + h, CornerRadius(r, r)),
        )
    }
}

/**
 * Crash-safe Compose [RenderEffect] blur for API 31+ transitions.
 * Returns null below Android 12 or whenever [radiusPx] is non-finite / < 0.5px so
 * `RenderEffect.createBlurEffect` can never throw [IllegalArgumentException].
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
