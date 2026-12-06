package com.music.storm.ui.launch

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.splashscreen.SplashScreen

// Ported 1:1 from Mochy-Music SplashScreenExit.kt:
// With the intro, the app already draws the same mark in the same spot under the splash so this
// fade only hides any sub-pixel difference between the two; without it, it's the whole exit.
private const val HandOffFadeMillis = 90L
private const val PlainFadeMillis = 200L

private val FadeEasing = PathInterpolator(0.4f, 0f, 1f, 1f)

/**
 * No hold and no zoom: the system splash steps aside the moment the app has drawn its first frame,
 * and when the intro plays it owns the mark from here on.
 */
fun SplashScreen.handOffToLaunchIntro(introPlays: () -> Boolean) {
    setOnExitAnimationListener { provider ->
        val root = provider.view
        ObjectAnimator.ofFloat(root, View.ALPHA, 1f, 0f).apply {
            duration = if (introPlays()) HandOffFadeMillis else PlainFadeMillis
            interpolator = FadeEasing
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    provider.remove()
                    LaunchGate.onSplashGone()
                }
            })
            start()
        }
    }
}
