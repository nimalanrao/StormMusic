package com.music.storm.data.mochy

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign

/**
 * 1:1 player-theme-only models ported from Mochy-Music's Look / Skin module format.
 * All non-player module surfaces (global theme, nav bar, mini player, sheets, code packs)
 * are intentionally ignored.
 */
@Immutable
data class MochyManifest(
    val id: String,
    val name: String,
    val version: String = "1.0",
    val description: String = "",
    val author: String = "",
    val icon: String? = null,
    val banner: String? = null,
    val font: MochyFontSpec? = null,
    val settings: List<MochySettingDef> = emptyList(),
    val players: List<MochySkinPlayer> = emptyList(),
    /** Local directory where unpacked ZIP assets live, or null for URL-only manifests. */
    val assetDir: String? = null,
    /** Base URL for relative image resolution on URL-imported manifests. */
    val baseUrl: String? = null,
)

@Immutable
data class MochyFontSpec(
    val regular: String? = null,
    val bold: String? = null,
)

@Immutable
data class MochySettingOption(
    val value: String,
    val label: String,
)

enum class MochySettingType { TEXT, TOGGLE, SLIDER, SELECT }

@Immutable
data class MochySettingDef(
    val key: String,
    val label: String,
    val type: MochySettingType,
    val defaultValue: String = "",
    val hint: String = "",
    val min: Float = 0f,
    val max: Float = 1f,
    val step: Float = 0.1f,
    val options: List<MochySettingOption> = emptyList(),
)

/** A selectable player style card inside Storm's PlayerSelector carousel. */
@Immutable
data class MochyStyleEntry(
    val key: String,
    val moduleId: String,
    val moduleName: String,
    val author: String,
    val playerId: String,
    val variantId: String?,
    val displayName: String,
    val player: MochySkinPlayer,
    val manifest: MochyManifest,
    val variantValues: Map<String, String> = emptyMap(),
)

@Immutable
data class MochySkinPlayer(
    val id: String,
    val name: String,
    val backgrounds: List<MochySkinBackground>,
    val dim: Float = 0f,
    val paddingDp: Float = 24f,
    val align: MochyAlign = MochyAlign.CENTER,
    val scroll: Boolean = false,
    val handle: Boolean = true,
    val designWidth: Float? = null,
    val scale: Float = 1f,
    val scaleSetting: String? = null,
    val header: List<MochySkinBlock> = emptyList(),
    val blocks: List<MochySkinBlock> = emptyList(),
    val variants: List<MochySkinVariant> = emptyList(),
    val customiseTitle: String? = null,
    val customiseKeys: List<String> = emptyList(),
    val menuButtonSide: MochyMenuSide = MochyMenuSide.END,
    val usesAudio: Boolean = false,
    val usesLyrics: Boolean = false,
    val usesQueue: Boolean = false,
    val usesMotion: Boolean = false,
)

@Immutable
data class MochySkinVariant(
    val id: String,
    val name: String,
    val values: Map<String, String> = emptyMap(),
    val player: MochySkinPlayer,
)

enum class MochyAlign { START, CENTER, END }
enum class MochyMenuSide { START, END, HIDDEN }

@Immutable
sealed interface MochySkinColor {
    data class Fixed(val color: Color) : MochySkinColor
    data class Token(val name: String) : MochySkinColor
    data class Setting(val key: String, val fallback: MochySkinColor) : MochySkinColor
}

@Immutable
data class MochySkinBackground(
    val type: String, // ambient, blurredCover, coverBlur, darkGradient, solid, tones, color, gradient, image, shader, liveCover
    val color: MochySkinColor? = null,
    val colors: List<MochySkinColor> = emptyList(),
    val image: String? = null,
    val shader: String? = null,
    val uniforms: Map<String, Float> = emptyMap(),
    val blurDp: Float = 36f,
    val dim: Float = 0f,
    val opacity: Float = 1f,
    val fallback: MochySkinBackground? = null,
)

@Immutable
data class MochySkinText(
    val sizeSp: Float? = null,
    val weight: FontWeight? = null,
    val color: MochySkinColor? = null,
    val lines: Int = 1,
    val upper: Boolean = false,
    val align: TextAlign? = null,
    val wrap: Boolean = false,
    val letterSpacingEm: Float = 0f,
)

@Immutable
data class MochySkinCondition(
    val raw: String,
    val negated: Boolean,
    val key: String,
    val expected: String? = null,
)

@Immutable
data class MochySkinMotion(
    val type: String, // float, sway, breathe, pulse, spin, beat, drift, zoom, shake
    val speed: Float = 1f,
    val amount: Float = 1f,
)

@Immutable
data class MochySkinEnter(
    val type: String, // fade, rise, drop, zoom, slideStart, slideEnd
    val delayMs: Int = 0,
    val durationMs: Int = 360,
)

@Immutable
data class MochyBlockStyle(
    val condition: MochySkinCondition? = null,
    val opacity: Float = 1f,
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val rotateDeg: Float = 0f,
    val scale: Float = 1f,
    val blurDp: Float = 0f,
    val motions: List<MochySkinMotion> = emptyList(),
    val enter: MochySkinEnter? = null,
    val pausedScale: Float? = null,
    val pausedAlpha: Float? = null,
    val pausedBlurDp: Float? = null,
    val grow: Boolean = false,
)

@Immutable
sealed interface MochySkinBlock {
    val style: MochyBlockStyle

    data class Cover(
        val shape: String = "rounded", // square, rounded, circle
        val cornerDp: Float = 20f,
        val sizeFraction: Float = 0.84f,
        val widthDp: Float? = null,
        val heightDp: Float? = null,
        val aspect: Float = 1f,
        val fitContain: Boolean = false,
        val spin: Boolean = false,
        val spinSpeed: Float = 1f,
        val frame: String? = null,
        val shadow: Boolean = true,
        val bleed: Boolean = false,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class SongField(
        val field: String, // title, artist, album
        val text: MochySkinText = MochySkinText(),
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Label(
        val template: String,
        val text: MochySkinText = MochySkinText(),
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Time(
        val show: String = "elapsed", // elapsed, remaining, length
        val text: MochySkinText = MochySkinText(),
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Picture(
        val image: String,
        val fallback: String? = null,
        val widthDp: Float? = null,
        val heightDp: Float? = null,
        val cornerDp: Float = 0f,
        val fitContain: Boolean = false,
        val tint: MochySkinColor? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Progress(
        val barStyle: String = "line", // line, thick, pill, thin
        val color: MochySkinColor? = null,
        val track: MochySkinColor? = null,
        val times: Boolean = true,
        val seek: Boolean = true,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Volume(
        val barStyle: String = "line",
        val color: MochySkinColor? = null,
        val track: MochySkinColor? = null,
        val icons: Boolean = true,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Controls(
        val sizeDp: Float = 56f,
        val plain: Boolean = false,
        val fill: MochySkinColor? = null,
        val icon: MochySkinColor? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Button(
        val action: String, // playPause, play, pause, prev, next, like, shuffle, repeat, lyrics, queue, forward, rewind, restart, more, menu, customise, close, volumeUp, volumeDown, mute, etc.
        val toggleKey: String? = null,
        val setKey: String? = null,
        val setValue: String? = null,
        val sizeDp: Float = 44f,
        val color: MochySkinColor? = null,
        val fill: MochySkinColor? = null,
        val image: String? = null,
        val imageOn: String? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Lyrics(
        val mode: String = "default", // default, flow, terminal, custom, mochy
        val heightDp: Float = 160f,
        val sizeSp: Float = 20f,
        val color: MochySkinColor? = null,
        val activeColor: MochySkinColor? = null,
        val align: TextAlign? = null,
        val blurDp: Float = 0f,
        val edgeFade: Boolean = true,
        val seek: Boolean = true,
        val gapDp: Float = 10f,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Visualizer(
        val vizStyle: String = "bars", // bars, mirror, wave, dots, ring
        val count: Int = 24,
        val heightDp: Float = 56f,
        val color: MochySkinColor? = null,
        val fill: Float = 0.65f,
        val round: Boolean = true,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class Space(
        val sizeDp: Float = 12f,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class RowBlock(
        val blocks: List<MochySkinBlock>,
        val gapDp: Float = 10f,
        val align: MochyAlign = MochyAlign.CENTER,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class ColumnBlock(
        val blocks: List<MochySkinBlock>,
        val gapDp: Float = 10f,
        val align: MochyAlign = MochyAlign.CENTER,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class StackBlock(
        val blocks: List<MochySkinBlock>,
        val align: String = "center",
        val heightDp: Float? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class PanelBox(
        val blocks: List<MochySkinBlock>,
        val horizontal: Boolean = false,
        val gapDp: Float = 8f,
        val paddingDp: Float = 14f,
        val cornerDp: Float = 20f,
        val fill: MochySkinColor? = null,
        val colors: List<MochySkinColor> = emptyList(),
        val gradient: String = "vertical",
        val strokeDp: Float = 0f,
        val strokeColor: MochySkinColor? = null,
        val glass: Boolean = false,
        val glassBlurDp: Float = 20f,
        val widthDp: Float? = null,
        val heightDp: Float? = null,
        val action: String? = null,
        val toggleKey: String? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class BlurBand(
        val radiusDp: Float = 24f,
        val colors: List<MochySkinColor> = emptyList(),
        val widthDp: Float? = null,
        val heightDp: Float = 64f,
        val cornerDp: Float = 0f,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class ShapeBlock(
        val shape: String = "rect", // rect, circle, pill, line
        val widthDp: Float? = null,
        val heightDp: Float = 4f,
        val color: MochySkinColor? = null,
        val colors: List<MochySkinColor> = emptyList(),
        val cornerDp: Float = 8f,
        val strokeDp: Float = 0f,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class VectorPath(
        val pathData: String,
        val viewBoxW: Float = 24f,
        val viewBoxH: Float = 24f,
        val widthDp: Float = 24f,
        val heightDp: Float = 24f,
        val fill: MochySkinColor? = null,
        val strokeDp: Float = 0f,
        val strokeColor: MochySkinColor? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class ShaderBlock(
        val shader: String,
        val uniforms: Map<String, Float> = emptyMap(),
        val widthDp: Float? = null,
        val heightDp: Float = 120f,
        val cornerDp: Float = 16f,
        val fallback: MochySkinColor? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class BottomBar(
        val barStyle: String = "pills", // cards, pills, volume
        val heightDp: Float = 48f,
        val cornerDp: Float = 24f,
        val fill: MochySkinColor? = null,
        val glass: Boolean = true,
        val color: MochySkinColor? = null,
        val gapDp: Float = 10f,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class QueueList(
        val limit: Int = 6,
        val covers: Boolean = true,
        val coverSizeDp: Float = 40f,
        val cornerDp: Float = 8f,
        val gapDp: Float = 8f,
        val heightDp: Float = 180f,
        val showNumbers: Boolean = false,
        val text: MochySkinText = MochySkinText(),
        val artistColor: MochySkinColor? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock

    data class ScrollBlock(
        val blocks: List<MochySkinBlock>,
        val horizontal: Boolean = false,
        val gapDp: Float = 10f,
        val heightDp: Float? = null,
        override val style: MochyBlockStyle = MochyBlockStyle(),
    ) : MochySkinBlock
}
