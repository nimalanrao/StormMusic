package com.music.storm.data.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 1:1 Zenith Liquid Glass clarity interpolation (0f = Clear, 0.5f = Balanced, 1f = Frosted).
 */
data class GlassClarity(val level: Float) {
    private val t = level.coerceIn(0f, 1f)

    private fun mix(clear: Float, balanced: Float, frosted: Float, soft: Boolean = false): Float =
        if (t <= 0.5f) {
            val u = t / 0.5f
            clear + (balanced - clear) * (if (soft) u * u else u)
        } else {
            balanced + (frosted - balanced) * ((t - 0.5f) / 0.5f)
        }

    val tintAlpha: Float = mix(0.12f, 0.30f, 0.46f)
    val blurScale: Float = mix(0.1f, 1f, 1.35f, soft = true)
    val saturation: Float = mix(1.4f, 1.5f, 1.5f)
    val resolutionScale: Float = mix(0.75f, 0.33f, 0.33f, soft = true)
    val lensScale: Float = mix(0.6f, 1f, 1f)
    val chromatic: Boolean = t >= 0.25f

    companion object {
        const val CLEAR_LEVEL = 0f
        const val BALANCED_LEVEL = 0.5f
        const val FROSTED_LEVEL = 1f
        val BALANCED = GlassClarity(BALANCED_LEVEL)
    }
}

/** 1:1 Zenith Liquid Glass surface effect multipliers layered on top of [GlassClarity]. */
data class GlassCustom(
    val blur: Float = 1f,
    val saturation: Float = 1f,
    val tint: Float = 1f,
    val refraction: Float = 1f,
    val refractionWidth: Float = 1f,
    val depth: Boolean = true,
    val rainbow: Float = RAINBOW_AUTO,
    val rim: Float = 1f,
    val shadow: Float = 1f,
    val quality: Float = 1f,
) {
    fun rainbowStrength(autoOn: Boolean): Float =
        if (rainbow < 0f) (if (autoOn) 1f else 0f) else rainbow

    fun coerced(): GlassCustom = copy(
        blur = blur.coerceIn(0f, 2.5f),
        saturation = saturation.coerceIn(0f, 2.5f),
        tint = tint.coerceIn(0f, 2.5f),
        refraction = refraction.coerceIn(0f, 2.5f),
        refractionWidth = refractionWidth.coerceIn(0.2f, 2.5f),
        rainbow = if (rainbow < 0f) RAINBOW_AUTO else rainbow.coerceIn(0f, 3f),
        rim = rim.coerceIn(0f, 1f),
        shadow = shadow.coerceIn(0f, 3f),
        quality = quality.coerceIn(0.5f, 1.5f),
    )

    companion object {
        const val RAINBOW_AUTO = -1f
        val DEFAULT = GlassCustom()
    }
}

/** 1:1 Zenith Liquid Glass tab-bar selection indicator tuning. */
data class GlassIndicator(
    val restLens: Boolean = true,
    val restRefraction: Float = 0.6f,
    val restRefractionWidth: Float = 0.8f,
    val liftRefraction: Float = 1f,
    val liftRefractionWidth: Float = 1f,
    val rainbow: Float = 1f,
    val depth: Boolean = true,
    val blur: Float = 1f,
    val saturation: Float = 1f,
    val brightness: Float = 1f,
    val fill: Float = 1f,
    val rim: Float = 1f,
    val innerShadow: Float = 1f,
    val innerRadius: Float = 1f,
    val shadow: Float = 1f,
    val lift: Float = 1f,
    val iconLift: Float = 1f,
    val squash: Float = 1f,
) {
    fun coerced(): GlassIndicator = copy(
        restRefraction = restRefraction.coerceIn(0f, 2.5f),
        restRefractionWidth = restRefractionWidth.coerceIn(0.2f, 2.5f),
        liftRefraction = liftRefraction.coerceIn(0f, 2.5f),
        liftRefractionWidth = liftRefractionWidth.coerceIn(0.2f, 2.5f),
        rainbow = rainbow.coerceIn(0f, 3f),
        blur = blur.coerceIn(0f, 3f),
        saturation = saturation.coerceIn(0f, 2.5f),
        brightness = brightness.coerceIn(0f, 4f),
        fill = fill.coerceIn(0f, 3f),
        rim = rim.coerceIn(0f, 2f),
        innerShadow = innerShadow.coerceIn(0f, 2f),
        innerRadius = innerRadius.coerceIn(0f, 3f),
        shadow = shadow.coerceIn(0f, 3f),
        lift = lift.coerceIn(0f, 2f),
        iconLift = iconLift.coerceIn(0f, 2f),
        squash = squash.coerceIn(0f, 3f),
    )

    companion object {
        val DEFAULT = GlassIndicator()
    }
}

/** Zenith's tuned iOS 27 Liquid Glass defaults. */
val DEFAULT_ZENITH_GLASS_CUSTOM = GlassCustom(
    blur = 0.804036498f,
    saturation = 1.13118494f,
    tint = 2.20377636f,
    refraction = 0.99f,
    refractionWidth = 0.36f,
    depth = true,
    rainbow = 0.011959076f,
    rim = 1f,
    shadow = 1.01953125f,
    quality = 0.5f,
)

val DEFAULT_ZENITH_GLASS_INDICATOR = GlassIndicator(
    restLens = true,
    restRefraction = 0.53536725f,
    restRefractionWidth = 2.5f,
    liftRefraction = 0.93f,
    liftRefractionWidth = 0.46f,
    rainbow = 1f,
    depth = false,
    blur = 0.275241852f,
    saturation = 1.37207079f,
    brightness = 4f,
    fill = 1.546875f,
    rim = 0.296875f,
    innerShadow = 1.00520849f,
    innerRadius = 3f,
    shadow = 1f,
    lift = 0.79f,
    iconLift = 0.19f,
    squash = 0.39f,
)

/** 1:1 Zenith nav bar geometry & spacing layout. */
data class GlassBarLayout(
    val tabIconSize: Float = 23.5f,
    val tabPadding: Float = 4f,
    val labelGap: Float = 1.5f,
    val pillInset: Float = 4.5f,
    val playerHeight: Float = 42.5f,
    val playerArt: Float = 30f,
    val playerTitleSize: Float = 13f,
    val playerArtistSize: Float = 12f,
    val componentGap: Float = 8.5f,
    val sideMargin: Float = 18f,
    val bottomLift: Float = 6f,
    val inlineGutter: Float = 23.5f,
    val inlineGap: Float = 6f,
    val inlineLift: Float = 7f,
    val edgeDepth: Float = 1.85f,
) {
    fun coerced(): GlassBarLayout = copy(
        tabIconSize = tabIconSize.coerceIn(16f, 36f),
        tabPadding = tabPadding.coerceIn(0f, 14f),
        labelGap = labelGap.coerceIn(0f, 8f),
        pillInset = pillInset.coerceIn(0f, 12f),
        playerHeight = playerHeight.coerceIn(32f, 64f),
        playerArt = playerArt.coerceIn(20f, 48f),
        playerTitleSize = playerTitleSize.coerceIn(10f, 18f),
        playerArtistSize = playerArtistSize.coerceIn(9f, 16f),
        componentGap = componentGap.coerceIn(0f, 24f),
        sideMargin = sideMargin.coerceIn(0f, 48f),
        bottomLift = bottomLift.coerceIn(0f, 48f),
        inlineGutter = inlineGutter.coerceIn(0f, 64f),
        inlineGap = inlineGap.coerceIn(0f, 32f),
        inlineLift = inlineLift.coerceIn(0f, 24f),
        edgeDepth = edgeDepth.coerceIn(1f, 3f),
    )

    companion object {
        val DEFAULT = GlassBarLayout()
    }
}

/** Compose-observable mirror of [GlassBarLayout] read live by nav bar layout & draw passes. */
object GlassBarMetrics {
    var layout by mutableStateOf(GlassBarLayout.DEFAULT)
        internal set
}

enum class GlassPreset(
    val label: String,
    val level: Float,
    val custom: GlassCustom,
    val indicator: GlassIndicator,
    val frosted: Boolean = false,
) {
    DEFAULT(
        label = "Zenith Default",
        level = 0.13f,
        custom = DEFAULT_ZENITH_GLASS_CUSTOM,
        indicator = DEFAULT_ZENITH_GLASS_INDICATOR,
    ),
    CLEAR(
        label = "Crystal Clear",
        level = GlassClarity.CLEAR_LEVEL,
        custom = DEFAULT_ZENITH_GLASS_CUSTOM.copy(blur = 0.55f, tint = 1.2f, refraction = 1.15f),
        indicator = DEFAULT_ZENITH_GLASS_INDICATOR,
    ),
    FROSTED(
        label = "Soft Frost",
        level = GlassClarity.FROSTED_LEVEL,
        custom = DEFAULT_ZENITH_GLASS_CUSTOM.copy(blur = 1.25f, tint = 1.6f),
        indicator = DEFAULT_ZENITH_GLASS_INDICATOR,
        frosted = true,
    );

    fun matches(level: Float, custom: GlassCustom, indicator: GlassIndicator, frosted: Boolean): Boolean =
        this.level == level && this.frosted == frosted && this.custom == custom && this.indicator == indicator
}

data class GlassUserPreset(
    val id: String,
    val name: String,
    val level: Float,
    val frosted: Boolean,
    val custom: GlassCustom,
    val indicator: GlassIndicator,
    val bar: GlassBarLayout,
) {
    fun matches(
        level: Float,
        frosted: Boolean,
        custom: GlassCustom,
        indicator: GlassIndicator,
        bar: GlassBarLayout,
    ): Boolean =
        this.level == level && this.frosted == frosted && this.custom == custom &&
            this.indicator == indicator && this.bar == bar
}

enum class GlassImportResult { OK, INVALID, FULL }

/**
 * Persistent 1:1 store for every Zenith Liquid Glass setting, nav bar metric, and
 * shareable `"zenith-glass:v1:"` user preset.
 */
object ZenithGlassSettings {
    const val USER_PRESETS_MAX = 20
    const val USER_PRESET_NAME_MAX = 24
    private const val SHARE_PREFIX = "zenith-glass:v1:"

    private var prefs: SharedPreferences? = null

    val glassClarity = MutableStateFlow(GlassClarity(GlassPreset.DEFAULT.level))
    val frostedGlass = MutableStateFlow(false)
    val glassCustom = MutableStateFlow(DEFAULT_ZENITH_GLASS_CUSTOM)
    val glassIndicator = MutableStateFlow(DEFAULT_ZENITH_GLASS_INDICATOR)
    val glassBar = MutableStateFlow(GlassBarLayout.DEFAULT)
    val glassUserPresets = MutableStateFlow<List<GlassUserPreset>>(emptyList())

    fun init(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
        val level = sharedPreferences.getFloat(KEY_CLARITY, GlassPreset.DEFAULT.level).coerceIn(0f, 1f)
        glassClarity.value = GlassClarity(level)
        frostedGlass.value = sharedPreferences.getBoolean(KEY_FROSTED, false)
        val c = DEFAULT_ZENITH_GLASS_CUSTOM
        glassCustom.value = GlassCustom(
            blur = sharedPreferences.getFloat(KEY_CUSTOM_BLUR, c.blur),
            saturation = sharedPreferences.getFloat(KEY_CUSTOM_SAT, c.saturation),
            tint = sharedPreferences.getFloat(KEY_CUSTOM_TINT, c.tint),
            refraction = sharedPreferences.getFloat(KEY_CUSTOM_REFRACT, c.refraction),
            refractionWidth = sharedPreferences.getFloat(KEY_CUSTOM_REFRACT_W, c.refractionWidth),
            depth = sharedPreferences.getBoolean(KEY_CUSTOM_DEPTH, c.depth),
            rainbow = sharedPreferences.getFloat(KEY_CUSTOM_RAINBOW, c.rainbow),
            rim = sharedPreferences.getFloat(KEY_CUSTOM_RIM, c.rim),
            shadow = sharedPreferences.getFloat(KEY_CUSTOM_SHADOW, c.shadow),
            quality = sharedPreferences.getFloat(KEY_CUSTOM_QUALITY, c.quality),
        ).coerced()
        val i = DEFAULT_ZENITH_GLASS_INDICATOR
        glassIndicator.value = GlassIndicator(
            restLens = sharedPreferences.getBoolean(KEY_IND_REST_LENS, i.restLens),
            restRefraction = sharedPreferences.getFloat(KEY_IND_REST_REF, i.restRefraction),
            restRefractionWidth = sharedPreferences.getFloat(KEY_IND_REST_W, i.restRefractionWidth),
            liftRefraction = sharedPreferences.getFloat(KEY_IND_LIFT_REF, i.liftRefraction),
            liftRefractionWidth = sharedPreferences.getFloat(KEY_IND_LIFT_W, i.liftRefractionWidth),
            rainbow = sharedPreferences.getFloat(KEY_IND_RAINBOW, i.rainbow),
            depth = sharedPreferences.getBoolean(KEY_IND_DEPTH, i.depth),
            blur = sharedPreferences.getFloat(KEY_IND_BLUR, i.blur),
            saturation = sharedPreferences.getFloat(KEY_IND_SAT, i.saturation),
            brightness = sharedPreferences.getFloat(KEY_IND_BRIGHT, i.brightness),
            fill = sharedPreferences.getFloat(KEY_IND_FILL, i.fill),
            rim = sharedPreferences.getFloat(KEY_IND_RIM, i.rim),
            innerShadow = sharedPreferences.getFloat(KEY_IND_INNER_SH, i.innerShadow),
            innerRadius = sharedPreferences.getFloat(KEY_IND_INNER_RAD, i.innerRadius),
            shadow = sharedPreferences.getFloat(KEY_IND_SHADOW, i.shadow),
            lift = sharedPreferences.getFloat(KEY_IND_LIFT, i.lift),
            iconLift = sharedPreferences.getFloat(KEY_IND_ICON_LIFT, i.iconLift),
            squash = sharedPreferences.getFloat(KEY_IND_SQUASH, i.squash),
        ).coerced()
        val b = GlassBarLayout.DEFAULT
        val loadedBar = GlassBarLayout(
            tabIconSize = sharedPreferences.getFloat(KEY_BAR_TAB_ICON, b.tabIconSize),
            tabPadding = sharedPreferences.getFloat(KEY_BAR_TAB_PAD, b.tabPadding),
            labelGap = sharedPreferences.getFloat(KEY_BAR_LABEL_GAP, b.labelGap),
            pillInset = sharedPreferences.getFloat(KEY_BAR_PILL_INSET, b.pillInset),
            playerHeight = sharedPreferences.getFloat(KEY_BAR_PLAYER_H, b.playerHeight),
            playerArt = sharedPreferences.getFloat(KEY_BAR_PLAYER_ART, b.playerArt),
            playerTitleSize = sharedPreferences.getFloat(KEY_BAR_PLAYER_TITLE, b.playerTitleSize),
            playerArtistSize = sharedPreferences.getFloat(KEY_BAR_PLAYER_ARTIST, b.playerArtistSize),
            componentGap = sharedPreferences.getFloat(KEY_BAR_COMP_GAP, b.componentGap),
            sideMargin = sharedPreferences.getFloat(KEY_BAR_SIDE_MARGIN, b.sideMargin),
            bottomLift = sharedPreferences.getFloat(KEY_BAR_BOTTOM_LIFT, b.bottomLift),
            inlineGutter = sharedPreferences.getFloat(KEY_BAR_INLINE_GUTTER, b.inlineGutter),
            inlineGap = sharedPreferences.getFloat(KEY_BAR_INLINE_GAP, b.inlineGap),
            inlineLift = sharedPreferences.getFloat(KEY_BAR_INLINE_LIFT, b.inlineLift),
            edgeDepth = sharedPreferences.getFloat(KEY_BAR_EDGE_DEPTH, b.edgeDepth),
        ).coerced()
        glassBar.value = loadedBar
        GlassBarMetrics.layout = loadedBar
        glassUserPresets.value = readUserPresets()
    }

    fun setGlassClarity(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        glassClarity.value = GlassClarity(clamped)
        prefs?.edit()?.putFloat(KEY_CLARITY, clamped)?.apply()
    }

    fun setFrostedGlass(value: Boolean) {
        frostedGlass.value = value
        prefs?.edit()?.putBoolean(KEY_FROSTED, value)?.apply()
    }

    fun setGlassCustom(value: GlassCustom) {
        val c = value.coerced()
        glassCustom.value = c
        prefs?.edit()
            ?.putFloat(KEY_CUSTOM_BLUR, c.blur)
            ?.putFloat(KEY_CUSTOM_SAT, c.saturation)
            ?.putFloat(KEY_CUSTOM_TINT, c.tint)
            ?.putFloat(KEY_CUSTOM_REFRACT, c.refraction)
            ?.putFloat(KEY_CUSTOM_REFRACT_W, c.refractionWidth)
            ?.putBoolean(KEY_CUSTOM_DEPTH, c.depth)
            ?.putFloat(KEY_CUSTOM_RAINBOW, c.rainbow)
            ?.putFloat(KEY_CUSTOM_RIM, c.rim)
            ?.putFloat(KEY_CUSTOM_SHADOW, c.shadow)
            ?.putFloat(KEY_CUSTOM_QUALITY, c.quality)
            ?.apply()
    }

    fun setGlassIndicator(value: GlassIndicator) {
        val i = value.coerced()
        glassIndicator.value = i
        prefs?.edit()
            ?.putBoolean(KEY_IND_REST_LENS, i.restLens)
            ?.putFloat(KEY_IND_REST_REF, i.restRefraction)
            ?.putFloat(KEY_IND_REST_W, i.restRefractionWidth)
            ?.putFloat(KEY_IND_LIFT_REF, i.liftRefraction)
            ?.putFloat(KEY_IND_LIFT_W, i.liftRefractionWidth)
            ?.putFloat(KEY_IND_RAINBOW, i.rainbow)
            ?.putBoolean(KEY_IND_DEPTH, i.depth)
            ?.putFloat(KEY_IND_BLUR, i.blur)
            ?.putFloat(KEY_IND_SAT, i.saturation)
            ?.putFloat(KEY_IND_BRIGHT, i.brightness)
            ?.putFloat(KEY_IND_FILL, i.fill)
            ?.putFloat(KEY_IND_RIM, i.rim)
            ?.putFloat(KEY_IND_INNER_SH, i.innerShadow)
            ?.putFloat(KEY_IND_INNER_RAD, i.innerRadius)
            ?.putFloat(KEY_IND_SHADOW, i.shadow)
            ?.putFloat(KEY_IND_LIFT, i.lift)
            ?.putFloat(KEY_IND_ICON_LIFT, i.iconLift)
            ?.putFloat(KEY_IND_SQUASH, i.squash)
            ?.apply()
    }

    fun setGlassBar(value: GlassBarLayout) {
        val b = value.coerced()
        glassBar.value = b
        GlassBarMetrics.layout = b
        prefs?.edit()
            ?.putFloat(KEY_BAR_TAB_ICON, b.tabIconSize)
            ?.putFloat(KEY_BAR_TAB_PAD, b.tabPadding)
            ?.putFloat(KEY_BAR_LABEL_GAP, b.labelGap)
            ?.putFloat(KEY_BAR_PILL_INSET, b.pillInset)
            ?.putFloat(KEY_BAR_PLAYER_H, b.playerHeight)
            ?.putFloat(KEY_BAR_PLAYER_ART, b.playerArt)
            ?.putFloat(KEY_BAR_PLAYER_TITLE, b.playerTitleSize)
            ?.putFloat(KEY_BAR_PLAYER_ARTIST, b.playerArtistSize)
            ?.putFloat(KEY_BAR_COMP_GAP, b.componentGap)
            ?.putFloat(KEY_BAR_SIDE_MARGIN, b.sideMargin)
            ?.putFloat(KEY_BAR_BOTTOM_LIFT, b.bottomLift)
            ?.putFloat(KEY_BAR_INLINE_GUTTER, b.inlineGutter)
            ?.putFloat(KEY_BAR_INLINE_GAP, b.inlineGap)
            ?.putFloat(KEY_BAR_INLINE_LIFT, b.inlineLift)
            ?.putFloat(KEY_BAR_EDGE_DEPTH, b.edgeDepth)
            ?.apply()
    }

    fun resetGlassBar() = setGlassBar(GlassBarLayout.DEFAULT)

    fun applyPreset(preset: GlassPreset) {
        setGlassClarity(preset.level)
        setGlassCustom(preset.custom)
        setGlassIndicator(preset.indicator)
        setFrostedGlass(preset.frosted)
    }

    fun resetAll() {
        applyPreset(GlassPreset.DEFAULT)
        resetGlassBar()
    }

    fun saveUserPreset(name: String): Boolean {
        val trimmed = name.trim().take(USER_PRESET_NAME_MAX)
        if (trimmed.isEmpty() || glassUserPresets.value.size >= USER_PRESETS_MAX) return false
        val preset = GlassUserPreset(
            id = java.util.UUID.randomUUID().toString(),
            name = trimmed,
            level = glassClarity.value.level,
            frosted = frostedGlass.value,
            custom = glassCustom.value,
            indicator = glassIndicator.value,
            bar = glassBar.value,
        )
        persistUserPresets(glassUserPresets.value + preset)
        return true
    }

    fun applyUserPreset(preset: GlassUserPreset) {
        setGlassClarity(preset.level)
        setGlassCustom(preset.custom)
        setGlassIndicator(preset.indicator)
        setGlassBar(preset.bar)
        setFrostedGlass(preset.frosted)
    }

    fun deleteUserPreset(id: String) {
        persistUserPresets(glassUserPresets.value.filterNot { it.id == id })
    }

    fun exportUserPreset(preset: GlassUserPreset): String {
        val json = presetToJson(preset).toString()
        val encoded = android.util.Base64.encodeToString(
            json.toByteArray(Charsets.UTF_8),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
        )
        return SHARE_PREFIX + encoded
    }

    fun importUserPreset(code: String): GlassImportResult {
        val body = code.substringAfter(SHARE_PREFIX, "").trim().takeWhile { !it.isWhitespace() }
        if (body.isEmpty()) return GlassImportResult.INVALID
        val parsed = runCatching {
            val raw = android.util.Base64.decode(
                body,
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
            )
            presetFromJson(org.json.JSONObject(String(raw, Charsets.UTF_8)))
        }.getOrNull() ?: return GlassImportResult.INVALID
        if (glassUserPresets.value.size >= USER_PRESETS_MAX) return GlassImportResult.FULL
        val base = parsed.name.trim().take(USER_PRESET_NAME_MAX).ifEmpty { "Preset" }
        var name = base
        var counter = 2
        while (glassUserPresets.value.any { it.name.equals(name, ignoreCase = true) }) {
            val suffix = " ($counter)"
            name = base.take(USER_PRESET_NAME_MAX - suffix.length) + suffix
            counter++
        }
        persistUserPresets(
            glassUserPresets.value + parsed.copy(id = java.util.UUID.randomUUID().toString(), name = name),
        )
        return GlassImportResult.OK
    }

    private fun persistUserPresets(list: List<GlassUserPreset>) {
        glassUserPresets.value = list
        val array = org.json.JSONArray()
        list.forEach { array.put(presetToJson(it)) }
        prefs?.edit()?.putString(KEY_USER_PRESETS, array.toString())?.apply()
    }

    private fun readUserPresets(): List<GlassUserPreset> {
        val raw = prefs?.getString(KEY_USER_PRESETS, null) ?: return emptyList()
        return runCatching {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).mapNotNull { idx ->
                runCatching { presetFromJson(array.getJSONObject(idx)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun org.json.JSONObject.putF(k: String, v: Float) = put(k, v.toDouble())
    private fun org.json.JSONObject.optF(k: String, d: Float) = optDouble(k, d.toDouble()).toFloat()

    private fun presetToJson(p: GlassUserPreset): org.json.JSONObject {
        val c = p.custom
        val i = p.indicator
        val b = p.bar
        val custom = org.json.JSONObject()
            .putF("blur", c.blur).putF("saturation", c.saturation).putF("tint", c.tint)
            .putF("refraction", c.refraction).putF("refractionWidth", c.refractionWidth)
            .put("depth", c.depth).putF("rainbow", c.rainbow).putF("rim", c.rim)
            .putF("shadow", c.shadow).putF("quality", c.quality)
        val indicator = org.json.JSONObject()
            .put("restLens", i.restLens).putF("restRefraction", i.restRefraction)
            .putF("restRefractionWidth", i.restRefractionWidth)
            .putF("liftRefraction", i.liftRefraction)
            .putF("liftRefractionWidth", i.liftRefractionWidth).putF("rainbow", i.rainbow)
            .put("depth", i.depth).putF("blur", i.blur).putF("saturation", i.saturation)
            .putF("brightness", i.brightness).putF("fill", i.fill).putF("rim", i.rim)
            .putF("innerShadow", i.innerShadow).putF("innerRadius", i.innerRadius)
            .putF("shadow", i.shadow).putF("lift", i.lift).putF("iconLift", i.iconLift)
            .putF("squash", i.squash)
        val bar = org.json.JSONObject()
            .putF("tabIconSize", b.tabIconSize).putF("tabPadding", b.tabPadding)
            .putF("labelGap", b.labelGap).putF("pillInset", b.pillInset)
            .putF("playerHeight", b.playerHeight).putF("playerArt", b.playerArt)
            .putF("playerTitleSize", b.playerTitleSize).putF("playerArtistSize", b.playerArtistSize)
            .putF("componentGap", b.componentGap).putF("sideMargin", b.sideMargin)
            .putF("bottomLift", b.bottomLift).putF("inlineGutter", b.inlineGutter)
            .putF("inlineGap", b.inlineGap).putF("inlineLift", b.inlineLift)
            .putF("edgeDepth", b.edgeDepth)
        return org.json.JSONObject()
            .put("id", p.id)
            .put("name", p.name)
            .putF("level", p.level)
            .put("frosted", p.frosted)
            .put("custom", custom)
            .put("indicator", indicator)
            .put("bar", bar)
    }

    private fun presetFromJson(obj: org.json.JSONObject): GlassUserPreset {
        val cObj = obj.optJSONObject("custom")
        val c = DEFAULT_ZENITH_GLASS_CUSTOM
        val custom = if (cObj != null) GlassCustom(
            blur = cObj.optF("blur", c.blur),
            saturation = cObj.optF("saturation", c.saturation),
            tint = cObj.optF("tint", c.tint),
            refraction = cObj.optF("refraction", c.refraction),
            refractionWidth = cObj.optF("refractionWidth", c.refractionWidth),
            depth = cObj.optBoolean("depth", c.depth),
            rainbow = cObj.optF("rainbow", c.rainbow),
            rim = cObj.optF("rim", c.rim),
            shadow = cObj.optF("shadow", c.shadow),
            quality = cObj.optF("quality", c.quality),
        ).coerced() else c

        val iObj = obj.optJSONObject("indicator")
        val i = DEFAULT_ZENITH_GLASS_INDICATOR
        val indicator = if (iObj != null) GlassIndicator(
            restLens = iObj.optBoolean("restLens", i.restLens),
            restRefraction = iObj.optF("restRefraction", i.restRefraction),
            restRefractionWidth = iObj.optF("restRefractionWidth", i.restRefractionWidth),
            liftRefraction = iObj.optF("liftRefraction", i.liftRefraction),
            liftRefractionWidth = iObj.optF("liftRefractionWidth", i.liftRefractionWidth),
            rainbow = iObj.optF("rainbow", i.rainbow),
            depth = iObj.optBoolean("depth", i.depth),
            blur = iObj.optF("blur", i.blur),
            saturation = iObj.optF("saturation", i.saturation),
            brightness = iObj.optF("brightness", i.brightness),
            fill = iObj.optF("fill", i.fill),
            rim = iObj.optF("rim", i.rim),
            innerShadow = iObj.optF("innerShadow", i.innerShadow),
            innerRadius = iObj.optF("innerRadius", i.innerRadius),
            shadow = iObj.optF("shadow", i.shadow),
            lift = iObj.optF("lift", i.lift),
            iconLift = iObj.optF("iconLift", i.iconLift),
            squash = iObj.optF("squash", i.squash),
        ).coerced() else i

        val bObj = obj.optJSONObject("bar")
        val b = GlassBarLayout.DEFAULT
        val bar = if (bObj != null) GlassBarLayout(
            tabIconSize = bObj.optF("tabIconSize", b.tabIconSize),
            tabPadding = bObj.optF("tabPadding", b.tabPadding),
            labelGap = bObj.optF("labelGap", b.labelGap),
            pillInset = bObj.optF("pillInset", b.pillInset),
            playerHeight = bObj.optF("playerHeight", b.playerHeight),
            playerArt = bObj.optF("playerArt", b.playerArt),
            playerTitleSize = bObj.optF("playerTitleSize", b.playerTitleSize),
            playerArtistSize = bObj.optF("playerArtistSize", b.playerArtistSize),
            componentGap = bObj.optF("componentGap", b.componentGap),
            sideMargin = bObj.optF("sideMargin", b.sideMargin),
            bottomLift = bObj.optF("bottomLift", b.bottomLift),
            inlineGutter = bObj.optF("inlineGutter", b.inlineGutter),
            inlineGap = bObj.optF("inlineGap", b.inlineGap),
            inlineLift = bObj.optF("inlineLift", b.inlineLift),
            edgeDepth = bObj.optF("edgeDepth", b.edgeDepth),
        ).coerced() else b

        return GlassUserPreset(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = obj.optString("name").ifBlank { "Preset" },
            level = obj.optF("level", GlassPreset.DEFAULT.level).coerceIn(0f, 1f),
            frosted = obj.optBoolean("frosted", false),
            custom = custom,
            indicator = indicator,
            bar = bar,
        )
    }

    private const val KEY_CLARITY = "zenith_glass_clarity_level"
    private const val KEY_FROSTED = "zenith_frosted_glass"
    private const val KEY_CUSTOM_BLUR = "zenith_glass_custom_blur"
    private const val KEY_CUSTOM_SAT = "zenith_glass_custom_saturation"
    private const val KEY_CUSTOM_TINT = "zenith_glass_custom_tint"
    private const val KEY_CUSTOM_REFRACT = "zenith_glass_custom_refraction"
    private const val KEY_CUSTOM_REFRACT_W = "zenith_glass_custom_refraction_width"
    private const val KEY_CUSTOM_DEPTH = "zenith_glass_custom_depth"
    private const val KEY_CUSTOM_RAINBOW = "zenith_glass_custom_rainbow"
    private const val KEY_CUSTOM_RIM = "zenith_glass_custom_rim"
    private const val KEY_CUSTOM_SHADOW = "zenith_glass_custom_shadow"
    private const val KEY_CUSTOM_QUALITY = "zenith_glass_custom_quality"
    private const val KEY_IND_REST_LENS = "zenith_glass_ind_rest_lens"
    private const val KEY_IND_REST_REF = "zenith_glass_ind_rest_refraction"
    private const val KEY_IND_REST_W = "zenith_glass_ind_rest_width"
    private const val KEY_IND_LIFT_REF = "zenith_glass_ind_lift_refraction"
    private const val KEY_IND_LIFT_W = "zenith_glass_ind_lift_width"
    private const val KEY_IND_RAINBOW = "zenith_glass_ind_rainbow"
    private const val KEY_IND_DEPTH = "zenith_glass_ind_depth"
    private const val KEY_IND_BLUR = "zenith_glass_ind_blur"
    private const val KEY_IND_SAT = "zenith_glass_ind_saturation"
    private const val KEY_IND_BRIGHT = "zenith_glass_ind_brightness"
    private const val KEY_IND_FILL = "zenith_glass_ind_fill"
    private const val KEY_IND_RIM = "zenith_glass_ind_rim"
    private const val KEY_IND_INNER_SH = "zenith_glass_ind_inner_shadow"
    private const val KEY_IND_INNER_RAD = "zenith_glass_ind_inner_radius"
    private const val KEY_IND_SHADOW = "zenith_glass_ind_shadow"
    private const val KEY_IND_LIFT = "zenith_glass_ind_lift"
    private const val KEY_IND_ICON_LIFT = "zenith_glass_ind_icon_lift"
    private const val KEY_IND_SQUASH = "zenith_glass_ind_squash"
    private const val KEY_BAR_TAB_ICON = "zenith_glass_bar_tab_icon"
    private const val KEY_BAR_TAB_PAD = "zenith_glass_bar_tab_padding"
    private const val KEY_BAR_LABEL_GAP = "zenith_glass_bar_label_gap"
    private const val KEY_BAR_PILL_INSET = "zenith_glass_bar_pill_inset"
    private const val KEY_BAR_PLAYER_H = "zenith_glass_bar_player_height"
    private const val KEY_BAR_PLAYER_ART = "zenith_glass_bar_player_art"
    private const val KEY_BAR_PLAYER_TITLE = "zenith_glass_bar_player_title"
    private const val KEY_BAR_PLAYER_ARTIST = "zenith_glass_bar_player_artist"
    private const val KEY_BAR_COMP_GAP = "zenith_glass_bar_component_gap"
    private const val KEY_BAR_SIDE_MARGIN = "zenith_glass_bar_side_margin"
    private const val KEY_BAR_BOTTOM_LIFT = "zenith_glass_bar_bottom_lift"
    private const val KEY_BAR_INLINE_GUTTER = "zenith_glass_bar_inline_gutter"
    private const val KEY_BAR_INLINE_GAP = "zenith_glass_bar_inline_gap"
    private const val KEY_BAR_INLINE_LIFT = "zenith_glass_bar_inline_lift"
    private const val KEY_BAR_EDGE_DEPTH = "zenith_glass_bar_edge_depth"
    private const val KEY_USER_PRESETS = "zenith_glass_user_presets"
}
