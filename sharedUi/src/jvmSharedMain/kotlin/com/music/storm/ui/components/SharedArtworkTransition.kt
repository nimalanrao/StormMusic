@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.music.storm.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** Shared-transition scope wrapping the main navigation host (Convx-style artwork morph). */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** AnimatedVisibilityScope for the active destination inside [AnimatedContent]. */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Connects a small cover card (Home, Search, Library, Radio, Detail) to the large
 * hero artwork on DetailScreen so tapping smoothly morphs the cover from small to big
 * and shrinks it back into place on back navigation.
 */
@Composable
fun Modifier.sharedArtworkCard(key: String?): Modifier {
    if (key.isNullOrBlank()) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@sharedArtworkCard.sharedElement(
            sharedContentState = rememberSharedContentState(key = "storm_art:$key"),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ ->
                spring(dampingRatio = 0.84f, stiffness = 360f)
            },
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = 2f,
        )
    }
}
