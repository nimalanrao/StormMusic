package com.music.storm.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clean, distinct SF-inspired monochrome iOS icons dedicated to Liquid Glass settings
 * so every single option has its own clear optical icon without repeating generic stars.
 */
object LiquidGlassIcons {
    private val Stroke = SolidColor(Color.Black)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    /** Glass droplet for global Liquid Glass toggle. */
    val LiquidDrop: ImageVector by lazy {
        icon("LiquidDrop") {
            path(
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                curveTo(12f, 3f, 6f, 10.2f, 6f, 14.5f)
                arcTo(6f, 6f, 0f, false, false, 18f, 14.5f)
                curveTo(18f, 10.2f, 12f, 3f, 12f, 3f)
                close()
            }
            path(stroke = Stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                moveTo(9.5f, 14.8f)
                arcTo(2.6f, 2.6f, 0f, false, false, 12f, 17.3f)
            }
        }
    }

    /** Preset dial / overlapping glass panes for Presets. */
    val PresetPanes: ImageVector by lazy {
        icon("PresetPanes") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 6.5f, 4f)
                horizontalLineTo(14.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 17f, 6.5f)
                verticalLineTo(14.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 17f)
                horizontalLineTo(6.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 4f, 14.5f)
                close()
            }
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 8.5f)
                horizontalLineTo(17.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 20f, 11f)
                verticalLineTo(17.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 17.5f, 20f)
                horizontalLineTo(11f)
                arcTo(2.5f, 2.5f, 0f, false, true, 8.5f, 17.5f)
                verticalLineTo(17f)
            }
        }
    }

    /** Sun rays for Vibrancy / color saturation. */
    val Vibrancy: ImageVector by lazy {
        icon("Vibrancy") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, false, 12f, 16f)
                arcTo(4f, 4f, 0f, true, false, 12f, 8f)
                close()
            }
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3f); verticalLineTo(5f)
                moveTo(12f, 19f); verticalLineTo(21f)
                moveTo(3f, 12f); horizontalLineTo(5f)
                moveTo(19f, 12f); horizontalLineTo(21f)
                moveTo(5.6f, 5.6f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.6f, 18.4f)
            }
        }
    }

    /** Soft dotted halo for Blur Radius. */
    val BlurRadius: ImageVector by lazy {
        icon("BlurRadius") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, true, false, 12f, 16.5f)
                arcTo(4.5f, 4.5f, 0f, true, false, 12f, 7.5f)
                close()
            }
            path(fill = Stroke) {
                moveTo(12f, 3.5f); arcTo(1.1f, 1.1f, 0f, true, false, 12f, 5.7f); arcTo(1.1f, 1.1f, 0f, true, false, 12f, 3.5f)
                moveTo(12f, 18.3f); arcTo(1.1f, 1.1f, 0f, true, false, 12f, 20.5f); arcTo(1.1f, 1.1f, 0f, true, false, 12f, 18.3f)
                moveTo(3.5f, 12f); arcTo(1.1f, 1.1f, 0f, true, false, 5.7f, 12f); arcTo(1.1f, 1.1f, 0f, true, false, 3.5f, 12f)
                moveTo(18.3f, 12f); arcTo(1.1f, 1.1f, 0f, true, false, 20.5f, 12f); arcTo(1.1f, 1.1f, 0f, true, false, 18.3f, 12f)
            }
        }
    }

    /** Pixel grid for Menu Backdrop Resolution. */
    val ResolutionGrid: ImageVector by lazy {
        icon("ResolutionGrid") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(10f, 4f); verticalLineTo(20f)
                moveTo(16f, 4f); verticalLineTo(20f)
                moveTo(4f, 10f); horizontalLineTo(20f)
                moveTo(4f, 16f); horizontalLineTo(20f)
            }
        }
    }

    /** Curved bezel for Lens Height. */
    val LensHeight: ImageVector by lazy {
        icon("LensHeight") {
            path(stroke = Stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 16f)
                quadTo(12f, 5f, 20f, 16f)
                moveTo(12f, 11f); verticalLineTo(19f)
                moveTo(9.5f, 16.5f); lineTo(12f, 19f); lineTo(14.5f, 16.5f)
            }
        }
    }

    /** Optical lens bend for Lens Amount. */
    val LensRefraction: ImageVector by lazy {
        icon("LensRefraction") {
            path(stroke = Stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f)
                quadTo(18f, 12f, 12f, 20f)
                quadTo(6f, 12f, 12f, 4f)
                close()
                moveTo(3f, 12f); horizontalLineTo(6.5f)
                moveTo(17.5f, 12f); horizontalLineTo(21f)
            }
        }
    }

    /** Overlapping RGB rings for Chromatic Aberration. */
    val ChromaticPrism: ImageVector by lazy {
        icon("ChromaticPrism") {
            path(stroke = Stroke, strokeLineWidth = 1.75f) {
                moveTo(12f, 5.5f); arcTo(4.2f, 4.2f, 0f, true, false, 12f, 13.9f); arcTo(4.2f, 4.2f, 0f, true, false, 12f, 5.5f)
                moveTo(8.5f, 11f); arcTo(4.2f, 4.2f, 0f, true, false, 8.5f, 19.4f); arcTo(4.2f, 4.2f, 0f, true, false, 8.5f, 11f)
                moveTo(15.5f, 11f); arcTo(4.2f, 4.2f, 0f, true, false, 15.5f, 19.4f); arcTo(4.2f, 4.2f, 0f, true, false, 15.5f, 11f)
            }
        }
    }

    /** Stacked planes for Depth Effect. */
    val DepthLayers: ImageVector by lazy {
        icon("DepthLayers") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(20f, 8.5f); lineTo(12f, 13f); lineTo(4f, 8.5f); close()
                moveTo(4f, 12.5f); lineTo(12f, 17f); lineTo(20f, 12.5f)
                moveTo(4f, 16.5f); lineTo(12f, 21f); lineTo(20f, 16.5f)
            }
        }
    }

    /** Swatch circle for Surface Tint / Colors. */
    val ColorSwatchIcon: ImageVector by lazy {
        icon("ColorSwatchIcon") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, false, 20.5f, 12f)
                curveTo(20.5f, 10.3f, 19.1f, 9.5f, 17.8f, 9.5f)
                horizontalLineTo(16f)
                arcTo(2f, 2f, 0f, false, true, 14f, 7.5f)
                verticalLineTo(5.8f)
                curveTo(14f, 4.4f, 13.1f, 3.5f, 12f, 3.5f)
                close()
            }
            path(fill = Stroke) {
                moveTo(8.2f, 9.8f); arcTo(1.2f, 1.2f, 0f, true, false, 8.2f, 12.2f); arcTo(1.2f, 1.2f, 0f, true, false, 8.2f, 9.8f)
                moveTo(9.8f, 14.8f); arcTo(1.2f, 1.2f, 0f, true, false, 9.8f, 17.2f); arcTo(1.2f, 1.2f, 0f, true, false, 9.8f, 14.8f)
                moveTo(14.5f, 14.2f); arcTo(1.2f, 1.2f, 0f, true, false, 14.5f, 16.6f); arcTo(1.2f, 1.2f, 0f, true, false, 14.5f, 14.2f)
            }
        }
    }

    /** Checkerboard transparency square for Opacity controls. */
    val OpacityChecker: ImageVector by lazy {
        icon("OpacityChecker") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            }
            path(fill = Stroke) {
                moveTo(5f, 5f); horizontalLineTo(12f); verticalLineTo(12f); horizontalLineTo(5f); close()
                moveTo(12f, 12f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(12f); close()
            }
        }
    }

    /** Capsule indicator for Selection Puck. */
    val SelectionPuck: ImageVector by lazy {
        icon("SelectionPuck") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(7f, 6.5f); horizontalLineTo(17f)
                arcTo(5.5f, 5.5f, 0f, false, true, 17f, 17.5f)
                horizontalLineTo(7f)
                arcTo(5.5f, 5.5f, 0f, false, true, 7f, 6.5f); close()
            }
            path(fill = Stroke) {
                moveTo(8f, 9f); horizontalLineTo(12.5f)
                arcTo(3f, 3f, 0f, false, true, 12.5f, 15f)
                horizontalLineTo(8f)
                arcTo(3f, 3f, 0f, false, true, 8f, 9f); close()
            }
        }
    }

    /** Specular rim glow outline for Highlight Rim. */
    val SpecularRim: ImageVector by lazy {
        icon("SpecularRim") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(7f, 5f); horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 7f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 17f, 19f)
                horizontalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 17f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 7f, 5f); close()
            }
            path(stroke = Stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 8.5f); lineTo(12f, 8.5f)
                moveTo(8f, 8.5f); lineTo(8f, 12.5f)
            }
        }
    }

    /** Half-filled circle for Adaptive Contrast. */
    val AdaptiveContrast: ImageVector by lazy {
        icon("AdaptiveContrast") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 4f); arcTo(8f, 8f, 0f, true, false, 12f, 20f); arcTo(8f, 8f, 0f, true, false, 12f, 4f); close()
            }
            path(fill = Stroke) {
                moveTo(12f, 4f); arcTo(8f, 8f, 0f, false, true, 12f, 20f); close()
            }
        }
    }

    /** Floating mini-player bar icon. */
    val MiniPlayerBar: ImageVector by lazy {
        icon("MiniPlayerBar") {
            path(stroke = Stroke, strokeLineWidth = 1.8f) {
                moveTo(5f, 7.5f); horizontalLineTo(19f)
                arcTo(4.5f, 4.5f, 0f, false, true, 19f, 16.5f)
                horizontalLineTo(5f)
                arcTo(4.5f, 4.5f, 0f, false, true, 5f, 7.5f); close()
            }
            path(fill = Stroke) {
                moveTo(7f, 10f); horizontalLineTo(10.5f); verticalLineTo(14f); horizontalLineTo(7f); close()
                moveTo(15f, 9.8f); lineTo(18.5f, 12f); lineTo(15f, 14.2f); close()
            }
        }
    }

    /** Bottom navigation dock icon. */
    val NavDock: ImageVector by lazy {
        icon("NavDock") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
                moveTo(4f, 14f); horizontalLineTo(20f)
            }
            path(fill = Stroke) {
                moveTo(8f, 16.5f); arcTo(1f, 1f, 0f, true, false, 8f, 16.51f)
                moveTo(12f, 16.5f); arcTo(1f, 1f, 0f, true, false, 12f, 16.51f)
                moveTo(16f, 16.5f); arcTo(1f, 1f, 0f, true, false, 16f, 16.51f)
            }
        }
    }

    /** Side panel rail icon. */
    val SidePanelRail: ImageVector by lazy {
        icon("SidePanelRail") {
            path(stroke = Stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
                moveTo(9.5f, 5f); verticalLineTo(19f)
            }
        }
    }

    /** Progressive top fade bars icon. */
    val ProgressiveFade: ImageVector by lazy {
        icon("ProgressiveFade") {
            path(stroke = Stroke, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 6f); horizontalLineTo(20f)
            }
            path(stroke = Stroke, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 11.5f); horizontalLineTo(20f)
            }
            path(stroke = Stroke, strokeLineWidth = 1.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 17f); horizontalLineTo(20f)
            }
        }
    }

    /** Vertical bleed height ruler icon. */
    val BleedDepth: ImageVector by lazy {
        icon("BleedDepth") {
            path(stroke = Stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 5f); horizontalLineTo(19f)
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(8.5f, 15.5f); lineTo(12f, 19f); lineTo(15.5f, 15.5f)
            }
        }
    }
}
