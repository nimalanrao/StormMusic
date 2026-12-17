package com.music.storm.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.abs

/**
 * Editable elements on the Now Playing screen, customizable via Storm's Player Studio Edit mode.
 */
enum class PlayerEditableElement(
    val id: String,
    val label: String,
    val shortLabel: String,
    val canMove: Boolean = true,
) {
    ARTWORK("artwork", "Artwork & Canvas", "Canvas"),
    BACKDROP_BLUR("blur", "Background Blur", "Blur", canMove = false),
    SONG_TEXT("text", "Title & Artist", "Text"),
    HEADER_ACTIONS("actions", "Star & 3-Dot", "★ · ⋯"),
    LYRICS_STRIP("lyrics", "Lyrics Bar", "Lyrics"),
    SEEK_BAR("seek", "Seek Bar", "Seek"),
    PLAY_BUTTON("play", "Play / Pause", "Play"),
    SKIP_BUTTONS("skip", "Prev / Next", "Skip"),
    VOLUME_BAR("volume", "Volume Bar", "Volume"),
    BOTTOM_BAR("bottom", "Bottom Bar", "Dock"),
}

/**
 * Exact normalized resting bounds (`0f..1f` relative to the portrait Now Playing root box)
 * of one editable slot on screen (e.g., `"skip_prev"` and `"skip_next"` both belong to [PlayerEditableElement.SKIP_BUTTONS]).
 */
@Immutable
data class NormalizedElementSlot(
    val slotKey: String,
    val element: PlayerEditableElement,
    val rect: Rect,
)

/**
 * Live registry populated by [NowPlayingScreen] and [PlayerControls] while the Player Studio
 * editor is open so outlines, hit-testing, and camera focus zoom lock 1:1 to real measured widgets.
 */
@Stable
class PlayerElementBoundsRegistry {
    internal var rootCoordinates: LayoutCoordinates? = null
    private val slots = mutableStateMapOf<String, NormalizedElementSlot>()

    fun updateRoot(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) rootCoordinates = coordinates
    }

    fun updateSlot(slotKey: String, element: PlayerEditableElement, coordinates: LayoutCoordinates) {
        val root = rootCoordinates?.takeIf { it.isAttached } ?: return
        if (!coordinates.isAttached) return
        val rootW = root.size.width.toFloat()
        val rootH = root.size.height.toFloat()
        if (rootW <= 1f || rootH <= 1f) return
        val box = try {
            root.localBoundingBoxOf(coordinates, clipBounds = false)
        } catch (_: IllegalArgumentException) {
            return
        }
        val norm = Rect(
            left = (box.left / rootW).coerceIn(0f, 1f),
            top = (box.top / rootH).coerceIn(0f, 1f),
            right = (box.right / rootW).coerceIn(0f, 1f),
            bottom = (box.bottom / rootH).coerceIn(0f, 1f),
        )
        if (norm.width <= 0.002f || norm.height <= 0.002f) return
        val prev = slots[slotKey]?.rect
        if (prev != null &&
            abs(prev.left - norm.left) < 0.001f &&
            abs(prev.top - norm.top) < 0.001f &&
            abs(prev.right - norm.right) < 0.001f &&
            abs(prev.bottom - norm.bottom) < 0.001f
        ) return
        slots[slotKey] = NormalizedElementSlot(slotKey, element, norm)
    }

    fun removeSlot(slotKey: String) {
        slots.remove(slotKey)
    }

    fun snapshot(): List<NormalizedElementSlot> = slots.values.toList()

    fun unionRectFor(element: PlayerEditableElement): Rect? {
        var l = Float.POSITIVE_INFINITY
        var t = Float.POSITIVE_INFINITY
        var r = Float.NEGATIVE_INFINITY
        var b = Float.NEGATIVE_INFINITY
        var found = false
        for (slot in slots.values) {
            if (slot.element == element) {
                found = true
                if (slot.rect.left < l) l = slot.rect.left
                if (slot.rect.top < t) t = slot.rect.top
                if (slot.rect.right > r) r = slot.rect.right
                if (slot.rect.bottom > b) b = slot.rect.bottom
            }
        }
        return if (found) Rect(l, t, r, b) else null
    }
}

/** Non-null only for the live Flagship player while the Player Studio editor is active. */
val LocalPlayerElementBounds = staticCompositionLocalOf<PlayerElementBoundsRegistry?> { null }

/**
 * Reports an editable element's un-transformed resting layout bounds to [LocalPlayerElementBounds].
 * Complete no-op during ordinary playback when no registry is provided.
 */
@Composable
fun Modifier.reportPlayerElementBounds(
    slotKey: String,
    element: PlayerEditableElement,
    enabled: Boolean = true,
): Modifier {
    val registry = LocalPlayerElementBounds.current ?: return this
    DisposableEffect(registry, slotKey, enabled) {
        if (!enabled) registry.removeSlot(slotKey)
        onDispose { registry.removeSlot(slotKey) }
    }
    if (!enabled) return this
    return this.onGloballyPositioned { coords ->
        registry.updateSlot(slotKey, element, coords)
    }
}

@Immutable
data class ElementTransform(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
) {
    val isDefault: Boolean get() = offsetX == 0f && offsetY == 0f && scale == 1f

    fun clamped(): ElementTransform = ElementTransform(
        offsetX = offsetX.coerceIn(-90f, 90f),
        offsetY = offsetY.coerceIn(-120f, 120f),
        scale = scale.coerceIn(0.70f, 1.40f),
    )
}

@Immutable
data class PlayerLayoutCustomization(
    /**
     * Background blur strength in `0f..100f`:
     * - `0f` = completely removed (pure black backdrop, zero blur)
     * - `60f` = default Flagship ambient blur
     * - `61f..100f` = amplified deep diffuse blur
     */
    val backdropBlurDp: Float = DEFAULT_BACKDROP_BLUR,
    val artwork: ElementTransform = ElementTransform(),
    val songText: ElementTransform = ElementTransform(),
    val headerActions: ElementTransform = ElementTransform(),
    val lyricsStrip: ElementTransform = ElementTransform(),
    val seekBar: ElementTransform = ElementTransform(),
    val playButton: ElementTransform = ElementTransform(),
    val skipButtons: ElementTransform = ElementTransform(),
    val volumeBar: ElementTransform = ElementTransform(),
    val bottomBar: ElementTransform = ElementTransform(),
) {
    val isDefault: Boolean
        get() = abs(backdropBlurDp - DEFAULT_BACKDROP_BLUR) < 0.5f &&
            artwork.isDefault &&
            songText.isDefault &&
            headerActions.isDefault &&
            lyricsStrip.isDefault &&
            seekBar.isDefault &&
            playButton.isDefault &&
            skipButtons.isDefault &&
            volumeBar.isDefault &&
            bottomBar.isDefault

    operator fun get(element: PlayerEditableElement): ElementTransform = when (element) {
        PlayerEditableElement.ARTWORK -> artwork
        PlayerEditableElement.BACKDROP_BLUR -> ElementTransform()
        PlayerEditableElement.SONG_TEXT -> songText
        PlayerEditableElement.HEADER_ACTIONS -> headerActions
        PlayerEditableElement.LYRICS_STRIP -> lyricsStrip
        PlayerEditableElement.SEEK_BAR -> seekBar
        PlayerEditableElement.PLAY_BUTTON -> playButton
        PlayerEditableElement.SKIP_BUTTONS -> skipButtons
        PlayerEditableElement.VOLUME_BAR -> volumeBar
        PlayerEditableElement.BOTTOM_BAR -> bottomBar
    }

    fun withElement(element: PlayerEditableElement, transform: ElementTransform): PlayerLayoutCustomization {
        val c = transform.clamped()
        return when (element) {
            PlayerEditableElement.ARTWORK -> copy(artwork = c)
            PlayerEditableElement.BACKDROP_BLUR -> this
            PlayerEditableElement.SONG_TEXT -> copy(songText = c)
            PlayerEditableElement.HEADER_ACTIONS -> copy(headerActions = c)
            PlayerEditableElement.LYRICS_STRIP -> copy(lyricsStrip = c)
            PlayerEditableElement.SEEK_BAR -> copy(seekBar = c)
            PlayerEditableElement.PLAY_BUTTON -> copy(playButton = c)
            PlayerEditableElement.SKIP_BUTTONS -> copy(skipButtons = c)
            PlayerEditableElement.VOLUME_BAR -> copy(volumeBar = c)
            PlayerEditableElement.BOTTOM_BAR -> copy(bottomBar = c)
        }
    }

    fun encode(): String {
        val parts = ArrayList<String>(10)
        parts += "bgblur=$backdropBlurDp"
        PlayerEditableElement.entries.forEach { el ->
            if (el != PlayerEditableElement.BACKDROP_BLUR) {
                val t = get(el)
                if (!t.isDefault) {
                    parts += "${el.id}=${t.offsetX},${t.offsetY},${t.scale}"
                }
            }
        }
        return parts.joinToString(";")
    }

    companion object {
        const val DEFAULT_BACKDROP_BLUR = 60f
        val Default = PlayerLayoutCustomization()

        fun decode(raw: String?): PlayerLayoutCustomization {
            if (raw.isNullOrBlank()) return Default
            var out = Default
            raw.split(';').forEach { token ->
                val eq = token.indexOf('=')
                if (eq <= 0) return@forEach
                val key = token.substring(0, eq)
                val value = token.substring(eq + 1)
                if (key == "bgblur") {
                    val b = value.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0f, 100f)
                        ?: DEFAULT_BACKDROP_BLUR
                    out = out.copy(backdropBlurDp = b)
                } else if (key == "blur") {
                    // Migrate legacy 0..40dp setting: legacy 0 meant "Default", positive values map to 60..100%.
                    val legacy = value.toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
                    val mapped = if (legacy <= 0.5f) DEFAULT_BACKDROP_BLUR else (60f + legacy).coerceIn(0f, 100f)
                    out = out.copy(backdropBlurDp = mapped)
                } else {
                    val el = PlayerEditableElement.entries.firstOrNull { it.id == key } ?: return@forEach
                    val nums = value.split(',')
                    if (nums.size == 3) {
                        val ox = nums[0].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
                        val oy = nums[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
                        val sc = nums[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: 1f
                        out = out.withElement(el, ElementTransform(ox, oy, sc))
                    }
                }
            }
            return out
        }
    }
}
