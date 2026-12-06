package com.music.storm.ui.components

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.storm.R
import com.music.storm.auth.GoogleAccountSession
import com.music.storm.auth.YouTubeProfile
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.icons.SfIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

/**
 * Shared anchor for [TopBarAccountButton] so [AccountProfileSelector] morphs directly
 * out of the circular profile avatar button and hides the static avatar while in flight.
 */
internal object AccountAvatarAnchor {
    @JvmField var bounds: Rect? = null
    var morphing: Boolean by mutableStateOf(false)
}

/** Shared compact selector for every visible YouTube account avatar, with circle->card morph and blur-fade. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AccountProfileSelector(
    visible: Boolean,
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    activeAvatarUrl: String?,
    hazeState: HazeState,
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
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val progress = remember { Animatable(0f) }
    var anchorSnapshot by remember { mutableStateOf<Rect?>(null) }

    DisposableEffect(Unit) {
        onDispose { AccountAvatarAnchor.morphing = false }
    }

    LaunchedEffect(visible) {
        if (visible) {
            anchorSnapshot = AccountAvatarAnchor.bounds
            AccountAvatarAnchor.morphing = !reduceMotion
            val tick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(tick)
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 120, easing = LinearEasing)
                } else {
                    spring(dampingRatio = 0.84f, stiffness = 420f)
                },
            )
        } else {
            progress.animateTo(
                0f,
                tween(
                    durationMillis = if (reduceMotion) 100 else 210,
                    easing = FastOutSlowInEasing,
                ),
            )
            AccountAvatarAnchor.morphing = false
            mounted = false
        }
    }

    BackHandler(enabled = visible, onBack = onDismiss)

    var managing by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) managing = false
    }

    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    val material = HazeMaterials.ultraThin(surface)
    val style = remember(material, dark) {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tints = listOf(
                HazeTint(
                    if (dark) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.28f),
                ),
            ),
            blurRadius = 28.dp,
            noiseFactor = material.noiseFactor,
            fallbackTint = HazeTint(
                if (dark) Color(0xCC121214) else Color(0xCCF5F5F7),
            ),
        )
    }

    val insets = WindowInsets.safeDrawing
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }
    val morphCornerPx = remember { mutableFloatStateOf(0f) }
    val morphShape = remember { AccountDynamicRoundedShape { morphCornerPx.floatValue } }
    val contentClipRect = remember { mutableStateOf(Rect.Zero) }
    val contentClipShape = remember {
        AccountDynamicClipShape(
            rect = { contentClipRect.value },
            cornerPx = { morphCornerPx.floatValue },
        )
    }
    val scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)
    val rimColor = if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)

    Layout(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() },
        content = {
            // 0: Scrim
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = visible,
                        onClick = onDismiss,
                    ),
            )
            // 1: Shadow plate following the exact morphing circle -> card silhouette
            Box(
                Modifier
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .iosMenuShadow(morphShape),
            )
            // 2: Morphing frosted surface container
            Box(
                Modifier
                    .pointerInput(Unit) {}
                    .clip(morphShape)
                    .then(
                        if (reduceDynamicBlur) {
                            Modifier.background(surface)
                        } else {
                            Modifier.optimizedHazeEffect(
                                state = hazeState,
                                style = style,
                            )
                        },
                    )
                    .border(0.5.dp, rimColor, morphShape),
            )
            // 3: Morphing avatar circle (blur-fades out as circle expands into the Switch Account card)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val clamped = progress.value.coerceIn(0f, 1f)
                        val fadeOut = (clamped / 0.28f).coerceIn(0f, 1f)
                        val avatarAlpha = 1f - fadeOut
                        alpha = if (reduceMotion) 0f else avatarAlpha
                        val s = lerp(1f, 0.78f, fadeOut)
                        scaleX = s
                        scaleY = s
                        renderEffect = if (!reduceMotion && !reduceDynamicBlur && avatarAlpha > 0.01f) {
                            safeBlurRenderEffect(fadeOut * 8.dp.toPx())
                        } else {
                            null
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (activeAvatarUrl != null) {
                    AsyncImage(
                        model = activeAvatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            // 4: Full-size Switch Account card content (blur-fades in/out inside the morphing rounded clip)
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
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 20.dp),
                ) {
                    Text(
                        stringResource(R.string.switch_account),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(24.dp, 22.dp, 24.dp, 12.dp),
                    )
                    accounts.forEach { account ->
                        Text(
                            account.email.ifBlank { account.name.ifBlank { stringResource(R.string.accounts) } },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp, 14.dp, 24.dp, 6.dp),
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
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth.coerceAtLeast(1)
        val height = constraints.maxHeight.coerceAtLeast(1)
        val horizontalMargin = 12.dp.roundToPx()
        val topInset = insets.getTop(this)
        val bottomInset = insets.getBottom(this)
        val topMargin = maxOf(topInset + 12.dp.roundToPx(), 56.dp.roundToPx())
        val cardWidth = (width - horizontalMargin * 2).coerceAtLeast(1)
        val maxCardHeight = (height - topMargin - bottomInset - 24.dp.roundToPx()).coerceAtLeast(1)

        val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        val cardContent = measurables[4].measure(
            Constraints(minWidth = cardWidth, maxWidth = cardWidth, maxHeight = maxCardHeight),
        )
        val cardW = cardContent.width.coerceAtLeast(1)
        val cardH = cardContent.height.coerceAtLeast(1)

        val targetRect = Rect(
            left = horizontalMargin.toFloat(),
            top = topMargin.toFloat(),
            right = (horizontalMargin + cardW).toFloat(),
            bottom = (topMargin + cardH).toFloat(),
        )

        val rawAnchor = anchorSnapshot?.translate(-overlayOffset)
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

        val circleRadiusPx = minOf(curW, curH) / 2f
        val cardRadiusPx = 28.dp.toPx()
        val shapeT = clampedP * clampedP * (3f - 2f * clampedP)
        val cornerPx = lerp(circleRadiusPx, cardRadiusPx, shapeT)
            .coerceIn(minOf(cardRadiusPx, circleRadiusPx), circleRadiusPx)
        morphCornerPx.floatValue = cornerPx

        val shadowPlate = measurables[1].measure(Constraints.fixed(curW, curH))
        val morphSurface = measurables[2].measure(Constraints.fixed(curW, curH))
        val avatarBoxSide = sourceRect.width.roundToInt().coerceAtLeast(1)
        val avatarPlaceable = measurables[3].measure(Constraints.fixed(avatarBoxSide, avatarBoxSide))

        val contentX = curX + curW - cardW
        val contentY = curY
        contentClipRect.value = Rect(
            left = (curX - contentX).toFloat(),
            top = (curY - contentY).toFloat(),
            right = (curX + curW - contentX).toFloat(),
            bottom = (curY + curH - contentY).toFloat(),
        )

        val avatarX = (curLeft + curW / 2f - avatarBoxSide / 2f).roundToInt()
        val avatarY = (curTop + curH / 2f - avatarBoxSide / 2f).roundToInt()

        layout(width, height) {
            scrimPlaceable.place(0, 0)
            shadowPlate.place(curX, curY)
            morphSurface.place(curX, curY)
            avatarPlaceable.place(avatarX, avatarY)
            cardContent.place(contentX, contentY)
        }
    }
}

private class AccountDynamicRoundedShape(
    private val cornerPx: () -> Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = cornerPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
        return Outline.Rounded(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)),
        )
    }
}

private class AccountDynamicClipShape(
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

@Composable
private fun ProfileRow(
    profile: YouTubeProfile,
    selected: Boolean,
    managing: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val description = stringResource(if (selected) R.string.selected_account else R.string.switch_account)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(role = Role.RadioButton, onClick = if (managing) onRemove else onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (profile.avatar != null) {
            AsyncImage(profile.avatar, null, Modifier.size(44.dp).clip(MaterialTheme.shapes.extraLarge))
        } else {
            Icon(SfIcons.AccountPlaceholder, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(14.dp))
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
    iconSize: Dp = 26.dp,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(iconSize), tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
