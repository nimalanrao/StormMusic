package com.music.storm.ui.components

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.music.storm.R
import com.music.storm.auth.GoogleAccountSession
import com.music.storm.auth.YouTubeProfile
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.icons.SfIcons
import dev.chrisbanes.haze.HazeState
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioMenuDragSelection
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphMotion
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphSurface
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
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

/**
 * Shared anchor for [TopBarAccountButton] so [AccountProfileSelector] morphs directly
 * out of the circular profile avatar button using Glasmio's 1:1 liquid-glass motion.
 */
internal object AccountAvatarAnchor {
    @JvmField var bounds: Rect? = null
    var morphing: Boolean by mutableStateOf(false)
    var morphProgress: Float by mutableFloatStateOf(0f)
    val dragSelection: GlasmioMenuDragSelection = GlasmioMenuDragSelection()
}

/**
 * Top-right account selector upgraded 1:1 to Glasmio's liquid-glass morph engine
 * (matching [IosMenuPopover]: C++ CASDF 2-lobe contour, AGSL refraction, clear glass,
 * continuous 34dp corners, interactive flex, and sliding Capsule row highlight).
 */
@Composable
fun AccountProfileSelector(
    visible: Boolean,
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    @Suppress("UNUSED_PARAMETER") activeAvatarUrl: String?,
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mounted by remember { mutableStateOf(visible) }
    if (visible && !mounted) mounted = true
    if (!mounted) return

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
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassAppearance = baseGlassAppearance
    val glassColors = remember(baseGlassColors, dark, glassTintStrength) {
        val baseAlpha = if (dark) 0.54f else 0.64f
        val scaledAlpha = (baseAlpha * glassTintStrength.coerceIn(
            AppSettings.MIN_GLASS_TINT_STRENGTH,
            AppSettings.MAX_GLASS_TINT_STRENGTH,
        )).coerceIn(0.08f, 0.92f)
        baseGlassColors.copy(
            container = (if (dark) Color(0xFF1C1C1E) else Color(0xFFF8F8FA)).copy(alpha = scaledAlpha),
        )
    }

    val liquidMotion = remember { LiquidMenuMorphMotion() }
    val menuDrag = AccountAvatarAnchor.dragSelection
    val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }
    val scrimAlpha = remember { Animatable(0f) }
    // 0f = avatar crisp & visible, 1f = avatar blurred & hidden while menu is open.
    val anchorHideProgress = remember { Animatable(0f) }

    var anchorSnapshot by remember { mutableStateOf<Rect?>(null) }
    var overlayOffsetInWindow by remember { mutableStateOf(Offset.Zero) }
    var overlayScreenOrigin by remember { mutableStateOf<Offset?>(null) }
    var panelTargetInOverlay by remember { mutableStateOf<Rect?>(null) }
    var panelSourceInOverlay by remember { mutableStateOf<Rect?>(null) }
    var measuredPanelHeight by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            AccountAvatarAnchor.morphing = false
            AccountAvatarAnchor.morphProgress = 0f
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { anchorHideProgress.value.coerceIn(0f, 1f) }.collect { hide ->
            if (AccountAvatarAnchor.morphing) {
                AccountAvatarAnchor.morphProgress = hide
            }
        }
    }

    var managing by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) managing = false
    }

    LaunchedEffect(visible, reduceMotion) {
        if (visible) {
            anchorSnapshot = AccountAvatarAnchor.bounds
            AccountAvatarAnchor.morphing = true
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
                liquidMotion.setOpeningDirection(false)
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
                // Shrink smoothly back into the avatar anchor center without forming a glass circle;
                // hold avatar hidden while the panel is still large, then smoothly blur-fade it back in.
                val origin = overlayScreenOrigin
                val sourceLocal = panelSourceInOverlay
                if (origin != null && sourceLocal != null && !sourceLocal.isEmpty) {
                    liquidMotion.updateClosingPoint(sourceLocal.translate(origin).center)
                }
                liquidMotion.setOpeningDirection(false)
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
            AccountAvatarAnchor.morphing = false
            AccountAvatarAnchor.morphProgress = 0f
            measuredPanelHeight = null
            panelTargetInOverlay = null
            mounted = false
        }
    }

    BackHandler(enabled = visible, onBack = onDismiss)

    val scrimColor = Color.Black.copy(alpha = if (dark) 0.06f else 0.04f)
    val insets = WindowInsets.safeDrawing

    CompositionLocalProvider(
        LocalGlassColors provides glassColors,
        LocalGlassAppearance provides glassAppearance,
    ) {
        val materialContext = rememberGlassMaterialContext()
        val retainedBody = remember {
            movableContentOf {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.switch_account),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
                    )
                    accounts.forEach { account ->
                        Text(
                            account.email.ifBlank { account.name.ifBlank { stringResource(R.string.accounts) } },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 4.dp),
                        )
                        account.profiles.forEach { profile ->
                            ProfileRow(
                                profile = profile,
                                selected = account.accountId == activeAccountId && profile.profileId == activeProfileId,
                                managing = managing,
                                onClick = { onSelect(account, profile); onDismiss() },
                                onRemove = { onRemoveAccount(account) },
                            )
                        }
                    }
                    SelectorAction(SfIcons.Add, stringResource(R.string.add_account), onClick = onAddAccount)
                    SelectorAction(SfIcons.Close, stringResource(R.string.manage_accounts)) { managing = !managing }
                    SelectorAction(SfIcons.Settings, stringResource(R.string.settings), onClick = onOpenSettings)
                }
            }
        }

        ProvideMenuDragTargets(
            drag = menuDrag,
            isReady = {
                visible && (reduceMotion || (liquidMotion.initialized && liquidMotion.frame.contentProgress >= 0.45f))
            },
        ) {
            val panelMotion = LocalMenuPanelMotion.current
            val panelFlex = panelMotion?.let {
                rememberMenuPanelFlex(
                    motion = it,
                    opensAbove = false,
                    isReady = { visible && (reduceMotion || (liquidMotion.initialized && liquidMotion.frame.contentProgress >= 0.45f)) },
                )
            }
            val selectionLayer = rememberMenuDragSelectionLayer {
                val origin = overlayScreenOrigin
                val target = panelTargetInOverlay
                if (origin != null && target != null) target.topLeft + origin else null
            }

            Layout(
                modifier = modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        overlayOffsetInWindow = coords.positionInWindow()
                        overlayScreenOrigin = coords.localToScreen(Offset.Zero)
                    }
                    .menuLongPressGestures(),
                content = {
                    // 0: Nearly-transparent dismiss scrim
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = scrimAlpha.value.coerceIn(0f, 1f) }
                            .background(scrimColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = visible,
                                onClick = onDismiss,
                            ),
                    )
                    // 1: Glasmio 1:1 LiquidMenuMorphSurface
                    val panelModifier = Modifier
                        .pointerInput(Unit) {}
                        .then(if (panelMotion != null && !reduceMotion) Modifier.menuPanelDrag(panelMotion) else Modifier)
                        .onGloballyPositioned { coords ->
                            val origin = coords.localToScreen(Offset.Zero)
                            panelFlex?.bounds = Rect(origin, Size(coords.size.width.toFloat(), coords.size.height.toFloat()))
                        }

                    Box(modifier = panelModifier) {
                        val contentBlock: @Composable () -> Unit = {
                            MenuDragSelectionContent(selectionLayer) {
                                retainedBody()
                            }
                        }

                        if (reduceMotion) {
                            Column(
                                Modifier
                                    .graphicsLayer { alpha = scrimAlpha.value.coerceIn(0f, 1f) }
                                    .navigationGlassBackground(
                                        backdrop = glasmioBackdrop,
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
                                contentBlock()
                            }
                        } else if (liquidMotion.initialized && overlayScreenOrigin != null && panelTargetInOverlay != null) {
                            val panelScreenOrigin = panelTargetInOverlay!!.topLeft + overlayScreenOrigin!!
                            LiquidMenuMorphSurface(
                                motion = liquidMotion,
                                screenOrigin = panelScreenOrigin,
                                backdrop = glasmioBackdrop,
                                exportChildBackdrop = false,
                                sourcePortal = null,
                                shaderPrograms = SharedLiquidMenuShaders.programs,
                                menuScale = { 1f },
                                transformOrigin = TransformOrigin(1f, 0f),
                                highlight = interactiveHighlight,
                                sourceHasGlassBackground = false,
                                sourceMaterial = NavigationGlassMaterial.Clear,
                                materialContext = materialContext,
                                contentModifier = selectionLayer?.modifier ?: Modifier,
                                panelTransform = panelFlex?.let { flex ->
                                    { flex.applyTo(this, liquidMotion.frame.contentProgress) }
                                },
                                content = { _ -> contentBlock() },
                            )
                        } else {
                            // Invisible 1-frame measurement host before LiquidMenuMorphSurface initializes.
                            Column(
                                Modifier
                                    .graphicsLayer { alpha = 0f }
                                    .clip(IosMenuShape)
                                    .padding(10.dp),
                            ) {
                                contentBlock()
                            }
                        }
                    }
                },
            ) { measurables, constraints ->
                val width = constraints.maxWidth.coerceAtLeast(1)
                val height = constraints.maxHeight.coerceAtLeast(1)
                val horizontalMargin = 12.dp.roundToPx()
                val topInset = insets.getTop(this)
                val bottomInset = insets.getBottom(this)
                val topMargin = maxOf(topInset + 12.dp.roundToPx(), 56.dp.roundToPx())
                val cardWidth = minOf(256.dp.roundToPx(), (width - horizontalMargin * 2).coerceAtLeast(1))
                val maxCardHeight = (height - topMargin - bottomInset - 24.dp.roundToPx()).coerceAtLeast(1)

                val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
                val lockedHeight = if (!reduceMotion && liquidMotion.initialized) measuredPanelHeight else null
                val cardPlaceable = measurables[1].measure(
                    if (lockedHeight != null) {
                        Constraints.fixed(cardWidth, lockedHeight.coerceIn(1, maxCardHeight))
                    } else {
                        Constraints(minWidth = cardWidth, maxWidth = cardWidth, maxHeight = maxCardHeight)
                    },
                )
                val cardW = cardPlaceable.width.coerceAtLeast(1)
                val cardH = cardPlaceable.height.coerceAtLeast(1)
                if (lockedHeight == null && cardH > 0 && measuredPanelHeight != cardH) {
                    measuredPanelHeight = cardH
                }

                val cardX = (width - horizontalMargin - cardW).coerceAtLeast(horizontalMargin)
                val cardY = topMargin
                val targetRect = Rect(
                    left = cardX.toFloat(),
                    top = cardY.toFloat(),
                    right = (cardX + cardW).toFloat(),
                    bottom = (cardY + cardH).toFloat(),
                )

                val rawAnchor = anchorSnapshot?.translate(-overlayOffsetInWindow)
                val validAnchor = rawAnchor?.takeIf {
                    it.width > 4f && it.height > 4f &&
                        it.center.x in 0f..width.toFloat() &&
                        it.center.y in 0f..height.toFloat()
                }
                val avatarSide = 36.dp.toPx()
                val sourceRect = if (validAnchor != null) {
                    val side = maxOf(validAnchor.width, validAnchor.height).coerceIn(32.dp.toPx(), 48.dp.toPx())
                    Rect(
                        left = validAnchor.center.x - side / 2f,
                        top = validAnchor.center.y - side / 2f,
                        right = validAnchor.center.x + side / 2f,
                        bottom = validAnchor.center.y + side / 2f,
                    )
                } else {
                    val right = width - horizontalMargin.toFloat()
                    val top = (topInset + 8.dp.toPx()).coerceAtMost(targetRect.top)
                    Rect(right - avatarSide, top, right, top + avatarSide)
                }

                if (panelTargetInOverlay != targetRect) panelTargetInOverlay = targetRect
                if (panelSourceInOverlay != sourceRect) panelSourceInOverlay = sourceRect

                layout(width, height) {
                    scrimPlaceable.place(0, 0)
                    cardPlaceable.place(cardX, cardY)
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(
    profile: YouTubeProfile,
    selected: Boolean,
    managing: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val description = stringResource(if (selected) R.string.selected_account else R.string.switch_account)
    if (managing) {
        HoldToConfirmRow(
            label = "${stringResource(R.string.sign_out)} · ${profile.name}",
            onConfirmed = onRemove,
            tint = MaterialTheme.colorScheme.error,
            centered = false,
            minHeight = 56.dp,
            modifier = Modifier.clip(Capsule()),
        )
        return
    }
    val highlight = rememberMenuItemHighlight()
    val action = onClick
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(Capsule())
            .menuDragTarget(
                enabled = true,
                onClick = action,
                shape = Capsule(),
                pressProgress = { highlight.pressProgress },
            )
            .then(highlight.gestureModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = action,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (profile.avatar != null) {
            AsyncImage(profile.avatar, null, Modifier.size(40.dp).clip(MaterialTheme.shapes.extraLarge))
        } else {
            Icon(SfIcons.AccountPlaceholder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            Text(
                profile.handle.ifBlank { stringResource(if (profile.isBrandAccount) R.string.brand_account else R.string.personal) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected && !managing) Icon(Icons.Rounded.Check, stringResource(R.string.selected_account), tint = MaterialTheme.colorScheme.primary)
        if (managing) Text(stringResource(R.string.sign_out), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SelectorAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit,
) {
    val highlight = rememberMenuItemHighlight()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(Capsule())
            .menuDragTarget(
                enabled = true,
                onClick = onClick,
                shape = Capsule(),
                pressProgress = { highlight.pressProgress },
            )
            .then(highlight.gestureModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(iconSize), tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.3).sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
