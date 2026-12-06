package com.music.storm.ui.launch

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import kotlin.math.roundToInt

/**
 * Quantized RenderEffect blur cache ported 1:1 from Mochy-Music's BlurEffectCache
 * for zero-allocation flight blur during [LaunchIntroOverlay].
 */
object BlurEffectCache {
    private val cache = LruCache<Int, RenderEffect>(48)

    fun element(radiusPx: Float): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (!radiusPx.isFinite() || radiusPx <= 0.5f) return null
        val clamped = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            radiusPx.coerceAtMost(54f)
        } else {
            radiusPx.coerceAtMost(120f)
        }
        val key = (clamped * 2f).roundToInt()
        cache.get(key)?.let { return it }
        val quantized = key / 2f
        val effect = runCatching {
            AndroidRenderEffect.createBlurEffect(
                quantized,
                quantized,
                Shader.TileMode.DECAL,
            ).asComposeRenderEffect()
        }.getOrNull() ?: return null
        cache.put(key, effect)
        return effect
    }
}
