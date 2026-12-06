package io.github.neoruaa.glasmio.ui

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon

/** Changes when a sidebar transition invalidates transient toolbar press feedback. */
val LocalGlasmioSidebarPressReset = staticCompositionLocalOf<Any?> { null }

@Composable
internal fun ListDisclosureChevron(tint: Color, fontSize: TextUnit = 17.sp) {
    SfIcon(
        "chevron.forward",
        null,
        modifier = Modifier.requiredSize(22.dp),
        size = 22.dp,
        fontSize = fontSize,
        weight = FontWeight(590),
        mirrored = true,
        tint = tint,
    )
}
