package com.music.storm.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.utils.containSheetGestures
import com.music.storm.ui.player.LocalPlayerFrost
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val POPUP_CARD_SHAPE = ALERT_SHAPE
private val POPUP_SCRIM_COLOR = Color.Black.copy(alpha = 0.42f)
private val POPUP_WIDTH = 320.dp
private val POPUP_CONTENT_MAX_HEIGHT = 420.dp

/**
 * The frosted card the output drawer's popups open into — the one
 * [AudioPipelineDialog] was drawn in, lifted out so the Cast picker is the same
 * object rather than a second one made to look like it.
 *
 * A scrim that dismisses, a card that swallows the tap so touching it does not,
 * a centred title and subtitle, a scrolling body, and a full-width closing
 * action. Fixed to the player's own dark palette rather than the theme-adaptive
 * one the settings dialogs use, since everything on the player is white alphas
 * whatever the app's light/dark theme is.
 *
 * [content] is the scrolling body, handed a [BoxScope] so a body can lay
 * something behind its rows — the pipeline draws its signal line there.
 */
@Composable
internal fun AudioPopupCard(
    hazeState: HazeState,
    title: String,
    subtitle: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val frost = LocalPlayerFrost.current
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val scale = remember { Animatable(if (reduceAnimation) 1f else ALERT_INITIAL_SCALE) }
    val cardAlpha = remember { Animatable(0f) }
    val scrimAlpha = remember { Animatable(0f) }
    val blurProgress = remember { Animatable(if (reduceAnimation) 0f else 1f) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceAnimation) {
            scale.snapTo(1f)
            blurProgress.snapTo(0f)
            coroutineScope {
                launch { cardAlpha.animateTo(1f, tween(110)) }
                launch { scrimAlpha.animateTo(1f, tween(110)) }
            }
        } else {
            val openSpec = tween<Float>(ALERT_OPEN_DURATION_MS, easing = AlertOpenEasing)
            coroutineScope {
                launch { scale.animateTo(1f, openSpec) }
                launch { cardAlpha.animateTo(1f, tween(290, easing = AlertOpenEasing)) }
                launch { scrimAlpha.animateTo(1f, tween(340, easing = AlertOpenEasing)) }
                launch { blurProgress.animateTo(0f, tween(340, easing = AlertOpenEasing)) }
            }
        }
    }

    val requestDismiss: () -> Unit = remember(scope, reduceAnimation) {
        {
            if (!dismissing) {
                dismissing = true
                scope.launch {
                    if (reduceAnimation) {
                        coroutineScope {
                            launch { cardAlpha.animateTo(0f, tween(90)) }
                            launch { scrimAlpha.animateTo(0f, tween(90)) }
                        }
                    } else {
                        val closeSpec = tween<Float>(ALERT_CLOSE_DURATION_MS, easing = FastOutSlowInEasing)
                        coroutineScope {
                            launch { scale.animateTo(0.92f, closeSpec) }
                            launch { cardAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing)) }
                            launch { scrimAlpha.animateTo(0f, closeSpec) }
                            launch { blurProgress.animateTo(0.72f, tween(180, easing = FastOutSlowInEasing)) }
                        }
                    }
                    latestOnDismiss()
                }
            }
        }
    }

    BackHandler(enabled = !dismissing, onBack = requestDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .containSheetGestures(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrimAlpha.value }
                .background(POPUP_SCRIM_COLOR)
                .clickable(
                    enabled = !dismissing,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = requestDismiss,
                ),
        )
        Box(
            modifier = Modifier.graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
                alpha = cardAlpha.value
                val blurPx = if (!reduceAnimation && !reduceDynamicBlur) {
                    blurProgress.value * 14.dp.toPx()
                } else {
                    0f
                }
                renderEffect = if (blurPx > 0.5f) safeBlurRenderEffect(blurPx) else null
            },
        ) {
            Column(
                modifier = Modifier
                    .width(POPUP_WIDTH)
                    .shadow(
                        elevation = 28.dp,
                        shape = POPUP_CARD_SHAPE,
                        ambientColor = Color.Black.copy(alpha = 0.72f),
                        spotColor = Color.Black.copy(alpha = 0.88f),
                    )
                    .clip(POPUP_CARD_SHAPE)
                    .then(
                        // The ⋯ menu's frost — see [PlayerDrawer], whose drawers
                        // these popups open from.
                        when {
                            reduceDynamicBlur -> Modifier.background(MenuFrostDark)
                            frost != null -> with(frost) {
                                Modifier.frostPanel(POPUP_CARD_SHAPE, MenuFrostDark.copy(alpha = MENU_FROST_ALPHA))
                            }
                            else -> Modifier.liveMenuFrost(hazeState, MenuFrostDark)
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.09f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f),
                            ),
                        ),
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.09f),
                                Color.Black.copy(alpha = 0.28f),
                            ),
                        ),
                        shape = POPUP_CARD_SHAPE,
                    )
                    // Swallows the tap before it reaches the scrim behind, so
                    // touching the card itself never dismisses it.
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 19.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.W600,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = subtitle,
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                        ),
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(max = POPUP_CONTENT_MAX_HEIGHT)
                        .verticalScroll(rememberScrollState()),
                    content = content,
                )

                // Full width: the default rule is indented to clear the pipeline's
                // icon lane, which left this one sitting right of centre.
                PipelineRule(Modifier)
                PipelineDoneAction(label = doneLabel, onClick = requestDismiss)
            }
        }
    }
}
