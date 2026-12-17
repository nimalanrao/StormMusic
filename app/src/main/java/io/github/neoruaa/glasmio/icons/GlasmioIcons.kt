package io.github.neoruaa.glasmio.icons

import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalSfToolbarSymbols = compositionLocalOf { false }
val LocalGlasmioSymbolTypeface = staticCompositionLocalOf<Typeface?> { null }

/**
 * Lightweight icon bridge for vendored Glasmio components inside Storm.
 * Supports both SF symbol name strings and Storm's custom [ImageVector] icons.
 */
@Immutable
sealed class SfSymbol {
    abstract val systemName: String
    open val codePoint: Int get() = 0

    @Immutable
    data class Named(override val systemName: String) : SfSymbol()

    @Immutable
    data class Vector(
        val imageVector: ImageVector,
        override val systemName: String = imageVector.name,
    ) : SfSymbol()

    companion object {
        val Search: SfSymbol = Named("magnifyingglass")
        val Checkmark: SfSymbol = Named("checkmark")
        val Ellipsis: SfSymbol = Named("ellipsis")
        val ChevronRight: SfSymbol = Named("chevron.right")
        val ChevronUpDown: SfSymbol = Named("chevron.up.chevron.down")
    }
}

private fun resolveSystemName(name: String): ImageVector = when (name) {
    "magnifyingglass" -> Icons.Rounded.Search
    "checkmark" -> Icons.Rounded.Check
    "ellipsis", "ellipsis.circle" -> Icons.Rounded.MoreHoriz
    "chevron.right", "chevron.forward" -> Icons.Rounded.ChevronRight
    "chevron.up.chevron.down" -> Icons.Rounded.UnfoldMore
    "xmark", "xmark.circle", "xmark.circle.fill" -> Icons.Rounded.Close
    "plus" -> Icons.Rounded.Add
    "trash" -> Icons.Rounded.Delete
    "heart", "heart.fill" -> Icons.Rounded.Favorite
    "square.and.arrow.up" -> Icons.Rounded.Share
    "house", "house.fill" -> Icons.Rounded.Home
    "gearshape", "gearshape.fill" -> Icons.Rounded.Settings
    "radio", "dot.radiowaves.left.and.right" -> Icons.Rounded.Radio
    "music.note.list", "rectangle.stack" -> Icons.Rounded.LibraryMusic
    "speaker.slash.fill", "speaker.slash" -> Icons.AutoMirrored.Rounded.VolumeOff
    "speaker.wave.1.fill" -> Icons.AutoMirrored.Rounded.VolumeMute
    "speaker.wave.2.fill" -> Icons.AutoMirrored.Rounded.VolumeDown
    "speaker.wave.3.fill", "speaker.fill" -> Icons.AutoMirrored.Rounded.VolumeUp
    else -> Icons.Rounded.MoreHoriz
}

@Composable
fun SfIcon(
    symbol: SfSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
    @Suppress("UNUSED_PARAMETER") fontSize: TextUnit = 16.sp,
    @Suppress("UNUSED_PARAMETER") weight: FontWeight = FontWeight.Normal,
    @Suppress("UNUSED_PARAMETER") mirrored: Boolean = false,
    @Suppress("UNUSED_PARAMETER") fontFeatureSettings: String? = null,
    @Suppress("UNUSED_PARAMETER") fitGlyphToBounds: Boolean = true,
) {
    val vector = when (symbol) {
        is SfSymbol.Vector -> symbol.imageVector
        is SfSymbol.Named -> resolveSystemName(symbol.systemName)
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = vector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size((size * 0.85f).coerceAtLeast(14.dp)),
        )
    }
}

@Composable
fun SfIcon(
    systemName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
    fontSize: TextUnit = 16.sp,
    weight: FontWeight = FontWeight.Normal,
    mirrored: Boolean = false,
    fontFeatureSettings: String? = null,
    fitGlyphToBounds: Boolean = true,
) {
    SfIcon(
        symbol = SfSymbol.Named(systemName),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
        size = size,
        fontSize = fontSize,
        weight = weight,
        mirrored = mirrored,
        fontFeatureSettings = fontFeatureSettings,
        fitGlyphToBounds = fitGlyphToBounds,
    )
}

@Composable
fun SfLeadingCheckmark(
    size: Dp,
    @Suppress("UNUSED_PARAMETER") weight: FontWeight,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    SfIcon(
        symbol = SfSymbol.Checkmark,
        contentDescription = null,
        modifier = modifier,
        tint = tint,
        size = size,
    )
}
