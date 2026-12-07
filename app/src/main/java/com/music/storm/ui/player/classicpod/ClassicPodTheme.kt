package com.music.storm.ui.player.classicpod

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * Exact ClassiPod color palette, hardware shell styles, and LCD gradients
 * ported 1:1 from Classipod-master (app_palette.dart, device_color.dart, ipod_gradients.dart).
 */
data class ClassicPodShellStyle(
    val frameGradient: List<Color>,
    val solidFrameColor: Color? = null,
    val wheelBackground: Color,
    val wheelBorder: Color,
    val centerButtonGradient: List<Color>,
    val buttonLabelColor: Color,
    val isDarkShell: Boolean,
)

enum class ClassicPodColor(val label: String, val style: ClassicPodShellStyle) {
    SILVER(
        label = "Silver",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFFF2F2F2), Color(0xFFADADAD)),
            wheelBackground = Color(0xFFFFFFFF),
            wheelBorder = Color(0xFFAEADAD),
            centerButtonGradient = listOf(Color(0xFFB1B1B0), Color(0xFFE1E1E1)),
            buttonLabelColor = Color(0xFF8793A0),
            isDarkShell = false,
        ),
    ),
    BLACK(
        label = "Black",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFF939295), Color(0xFF262527)),
            wheelBackground = Color(0xFF212122),
            wheelBorder = Color(0xFF1D1D1D),
            centerButtonGradient = listOf(Color(0xFF282829), Color(0xFF676467)),
            buttonLabelColor = Color(0xFFF2F2F2),
            isDarkShell = true,
        ),
    ),
    OLED_BLACK(
        label = "OLED Black",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFF000000), Color(0xFF000000)),
            solidFrameColor = Color(0xFF000000),
            wheelBackground = Color(0xFF121212),
            wheelBorder = Color(0xFF222222),
            centerButtonGradient = listOf(Color(0xFF161617), Color(0xFF2E2E30)),
            buttonLabelColor = Color(0xFFE8EAED),
            isDarkShell = true,
        ),
    ),
    RED(
        label = "Red",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFFE74954), Color(0xFF7C0015)),
            wheelBackground = Color(0xFF050505),
            wheelBorder = Color(0xFF1D1D1D),
            centerButtonGradient = listOf(Color(0xFFFF5F6D), Color(0xFF9A001F)),
            buttonLabelColor = Color(0xFFF7F7F2),
            isDarkShell = true,
        ),
    ),
    BLUE(
        label = "Blue",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFF9FD3FF), Color(0xFF0F4C9A)),
            wheelBackground = Color(0xFF1F61B3),
            wheelBorder = Color(0xFF3E7DD3),
            centerButtonGradient = listOf(Color(0xFF4D8FE6), Color(0xFF1C4F9A)),
            buttonLabelColor = Color(0xFFF8FCFF),
            isDarkShell = true,
        ),
    ),
    GOLD(
        label = "Gold",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFFFFF3C3), Color(0xFFB27700)),
            wheelBackground = Color(0xFF050505),
            wheelBorder = Color(0xFF1D1D1D),
            centerButtonGradient = listOf(Color(0xFFFFE28C), Color(0xFFD08900)),
            buttonLabelColor = Color(0xFFF7F7F2),
            isDarkShell = true,
        ),
    ),
    GREEN(
        label = "Green",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFFE0FF97), Color(0xFF0E5C2A)),
            wheelBackground = Color(0xFF050505),
            wheelBorder = Color(0xFF1D1D1D),
            centerButtonGradient = listOf(Color(0xFFC8FF6E), Color(0xFF4AA12A)),
            buttonLabelColor = Color(0xFFF7F7F2),
            isDarkShell = true,
        ),
    ),
    PURPLE(
        label = "Purple",
        style = ClassicPodShellStyle(
            frameGradient = listOf(Color(0xFFE6C9FF), Color(0xFF6A1B9A)),
            wheelBackground = Color(0xFF050505),
            wheelBorder = Color(0xFF1D1D1D),
            centerButtonGradient = listOf(Color(0xFFF3DFFF), Color(0xFFB04CCC)),
            buttonLabelColor = Color(0xFFF7F7F2),
            isDarkShell = true,
        ),
    );

    companion object {
        const val CUSTOM_PREFIX = "CUSTOM:#"

        fun fromName(name: String?): ClassicPodColor =
            entries.firstOrNull { it.name == name } ?: SILVER

        fun isCustom(name: String?): Boolean =
            name != null && name.startsWith(CUSTOM_PREFIX)

        fun parseCustomColor(name: String?): Color? {
            if (name == null || !name.startsWith(CUSTOM_PREFIX)) return null
            val hex = name.removePrefix(CUSTOM_PREFIX)
            val rgb = hex.toLongOrNull(16) ?: return null
            return Color((0xFF000000L or (rgb and 0xFFFFFFL)).toInt())
        }

        fun formatCustomColor(color: Color): String {
            val rgb = color.toArgb() and 0xFFFFFF
            return CUSTOM_PREFIX + "%06X".format(rgb)
        }

        fun styleForCustomColor(base: Color): ClassicPodShellStyle {
            val lightShell = base.luminance() > 0.72f
            return ClassicPodShellStyle(
                frameGradient = listOf(
                    lerp(base, Color.White, 0.30f),
                    lerp(base, Color.Black, 0.34f),
                ),
                wheelBackground = if (lightShell) Color(0xFFFFFFFF) else Color(0xFF0E0E10),
                wheelBorder = if (lightShell) Color(0xFFAEADAD) else Color(0xFF1D1D1D),
                centerButtonGradient = listOf(
                    lerp(base, Color.White, 0.18f),
                    lerp(base, Color.Black, 0.22f),
                ),
                buttonLabelColor = if (lightShell) Color(0xFF6E7884) else Color(0xFFF7F7F2),
                isDarkShell = base.luminance() <= 0.55f,
            )
        }

        fun resolveStyle(name: String?): ClassicPodShellStyle =
            parseCustomColor(name)?.let(::styleForCustomColor) ?: fromName(name).style

        fun resolveLabel(name: String?): String =
            if (isCustom(name)) {
                "Custom (#${name!!.removePrefix(CUSTOM_PREFIX)})"
            } else {
                fromName(name).label
            }
    }
}

enum class ClassicPodHaptics(val label: String) {
    OFF("Off"),
    LIGHT("Light"),
    MEDIUM("Medium"),
    STRONG("Strong");

    companion object {
        fun fromName(name: String?): ClassicPodHaptics =
            entries.firstOrNull { it.name == name } ?: LIGHT
    }
}

object ClassicPodPalette {
    val ScreenBezel = Color(0xFF000000)

    // Light LCD
    val LightScreenBg = Color(0xFFFFFFFF)
    val LightPrimaryText = Color(0xFF000000)
    val LightSecondaryText = Color(0xFF555555)
    val LightDivider = Color(0xFFF2F2F2)
    val LightStatusBorder = Color(0xFF6A6A6A)
    val LightSliderBorder = Color(0xFFC5C5C5)
    val LightRatingIcon = Color(0xFF606060)

    // Dark LCD
    val DarkScreenBg = Color(0xFF121418)
    val DarkPrimaryText = Color(0xFFE8EAED)
    val DarkSecondaryText = Color(0xFFB0B6C0)
    val DarkDivider = Color(0xFF3A3A3C)
    val DarkStatusBorder = Color(0xFF3E4045)
    val DarkSliderBorder = Color(0xFF4A4A4C)
    val DarkRatingIcon = Color(0xFFD6DBE3)

    // Shared accents
    val SelectedText = Color(0xFFFFFFFF)
    val PlaybackBlue = Color(0xFF3DC4F1)
    val SelectedTopBorder = Color(0xFF9ADEF8)
    val SelectedBottomBorder = Color(0xFF154E83)
    val BatteryOutline = Color(0xFF69696A)

    fun statusBarBrush(dark: Boolean): Brush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF333942), Color(0xFF22272E)))
    } else {
        Brush.verticalGradient(
            0f to Color(0xFFFAFAFA),
            0.53f to Color(0xFFD1D1D1),
            1f to Color(0xFFABABAB),
        )
    }

    fun selectionBrush(dark: Boolean): Brush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF245F95), Color(0xFF194775)))
    } else {
        Brush.verticalGradient(
            0f to Color(0xFF3EABE3),
            0.4f to Color(0xFF339CDD),
            1f to Color(0xFF1584D3),
        )
    }

    fun splitPreviewBrush(dark: Boolean): Brush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF303741), Color(0xFF1A1F26)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF9BA7B4), Color(0xFF4C5258)))
    }

    fun sliderTrackBrush(dark: Boolean): Brush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF2B2B2D), Color(0xFF3A3A3C)))
    } else {
        Brush.verticalGradient(
            0f to Color(0xFFFFFFFF),
            0.6f to Color(0xFFE3E3E3),
            1f to Color(0xFFEDEDED),
        )
    }

    val ProgressBrush: Brush = Brush.verticalGradient(
        0f to Color(0xFF7E97D7),
        0.08f to Color(0xFF86ABFF),
        0.46f to Color(0xFF66A3FF),
        0.54f to Color(0xFF3D89EB),
        0.69f to Color(0xFF32A3FF),
        0.92f to Color(0xFF5CBBFF),
        1f to Color(0xFF5C9ED0),
    )

    val BatteryFillBrush: Brush = Brush.verticalGradient(
        0f to Color(0xFF98CA85),
        0.22f to Color(0xFFD1FFB9),
        0.44f to Color(0xFF9BE882),
        0.56f to Color(0xFF4AA630),
        0.89f to Color(0xFF339D22),
        1f to Color(0xFF39882D),
    )

    val LowBatteryBrush: Brush = Brush.verticalGradient(
        listOf(Color(0xFFBE836F), Color(0xFF923E1F)),
    )

    val BatteryTrackBrush: Brush = Brush.verticalGradient(
        listOf(Color(0xFF55585B), Color(0xFFA2A4A6)),
    )
}
