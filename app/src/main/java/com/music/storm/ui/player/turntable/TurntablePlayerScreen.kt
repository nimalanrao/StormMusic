package com.music.storm.ui.player.turntable

import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.music.storm.data.lyrics.LyricAlignment
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.model.Song
import com.music.storm.playback.PlaybackPosition
import com.music.storm.ui.components.menuAnchor
import com.music.storm.ui.player.FullArtworkBlurBackdrop
import com.music.storm.ui.player.PlayerBackHandler
import com.music.storm.ui.player.rememberFullArtworkBlurImage
import com.music.storm.ui.theme.SFProDisplay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// 1:1 Mochy-Music Turntable Geometry, Procedural Vinyl & Tonearm Art (TurntableArt.kt + DiscCover.kt)
// =================================================================================================

private const val RecordDiameter = 1.406f
private const val RecordCenterX = 0.162f
private const val RecordCenterYByWidth = 0.703f
private const val RecordArtFraction = 0.526f
private const val RecordRadius = RecordDiameter / 2f

private const val SpinDegreesPerSecond = 26f

private val VinylTrackGaps = floatArrayOf(0.665f, 0.745f, 0.83f, 0.905f)
private val VinylBlack = Color(0xFF09090A)
private val LabelFallback = Color(0xFF27303B)

private const val PivotX = 0.895f
private const val PivotY = 0.125f
private const val ArmLength = 0.876f
private const val ArmHeadBend = 27f
private const val ArmHeadLength = 0.145f
private const val ArmStylusAlong = 0.115f

private const val BaseCenterX = 0.885f
private const val BaseHalfWidth = 0.1f
private const val BaseTop = 0.02f
private const val BaseBottom = 0.4f

private const val ArcRadius = 1.03f
private const val PeekMs = 3_000L
private const val LabelGapDegrees = 3.5f

private val TurntablePillWidth = 59.dp
private val TurntablePillHeight = 42.dp
private val TurntablePillGap = 11.dp
private val TurntableChevronSize = 43.dp
private val TurntableSideMargin = 30.dp
private val TurntablePillFill = Color.White.copy(alpha = 0.08f)

private val Aluminium = arrayOf(
    0.00f to Color(0xFF55585C), 0.10f to Color(0xFF6F7277), 0.30f to Color(0xFF8B8E93),
    0.52f to Color(0xFFA3A6AA), 0.66f to Color(0xFFBDC0C3), 0.76f to Color(0xFFD6D8DB),
    0.84f to Color(0xFFC3C5C8), 0.93f to Color(0xFF919498), 1.00f to Color(0xFF606368),
)
private val Anodised = arrayOf(
    0.00f to Color(0xFF09090A), 0.40f to Color(0xFF161618), 0.68f to Color(0xFF26272A),
    0.80f to Color(0xFF3A3B3F), 0.90f to Color(0xFF242528), 1.00f to Color(0xFF0F0F11),
)
private val FingerLift = arrayOf(
    0.00f to Color(0xFF3C3E42), 0.55f to Color(0xFF7A7D82), 0.75f to Color(0xFFA9ACB0), 1.00f to Color(0xFF55585C),
)

private class ArmFinish(val faceLit: Color, val faceShade: Color, val side: Color)
private val MatteFinish = ArmFinish(Color(0xFF2B2C2F), Color(0xFF18191B), Color(0xFF0C0C0E))
private val CapFinish = ArmFinish(Color(0xFF303135), Color(0xFF1B1C1E), Color(0xFF0D0D0F))
private val ShellFinish = ArmFinish(Color(0xFF34353A), Color(0xFF1F2023), Color(0xFF111113))

private fun rad(degrees: Float) = Math.toRadians(degrees.toDouble()).toFloat()
private fun deg(radians: Float) = Math.toDegrees(radians.toDouble()).toFloat()

private val StylusReach = hypot(
    ArmLength + ArmStylusAlong * cos(rad(ArmHeadBend)),
    ArmStylusAlong * sin(rad(ArmHeadBend)),
)
private val StylusDegrees = deg(
    atan2(
        ArmStylusAlong * sin(rad(ArmHeadBend)),
        ArmLength + ArmStylusAlong * cos(rad(ArmHeadBend)),
    ),
)

private fun tubeDegreesFor(fraction: Float): Float {
    val vx = RecordCenterX - PivotX
    val vy = RecordCenterYByWidth - PivotY
    val v = hypot(vx, vy)
    val r = fraction * RecordRadius
    val turn = acos(((StylusReach * StylusReach + v * v - r * r) / (2f * StylusReach * v)).coerceIn(-1f, 1f))
    return deg(atan2(vy, vx)) - deg(turn) - StylusDegrees
}

private val StartDegrees = tubeDegreesFor(0.94f)
private val EndDegrees = tubeDegreesFor(RecordArtFraction + 0.075f)

private fun vinylHash(i: Int): Float {
    val s = sin(i * 12.9898f + 78.233f) * 43758.547f
    return s - floor(s)
}

private fun sheenBrush(center: Offset, peak: Float, power: Double, floorVal: Float = 0f): Brush {
    val steps = 180
    val stops = Array(steps + 1) { i ->
        val f = i / steps.toFloat()
        val c = abs(cos(f * 2.0 * Math.PI)).pow(power).toFloat()
        f to Color.White.copy(alpha = floorVal + (peak - floorVal) * c)
    }
    return Brush.sweepGradient(*stops, center = center)
}

private fun grooveBands(center: Offset, radius: Float, from: Float, to: Float, bandPx: Float): Brush {
    val n = ((to - from) * radius / bandPx).toInt().coerceIn(12, 200)
    val stops = ArrayList<Pair<Float, Color>>(n + 3)
    stops += 0f to Color.Transparent
    for (i in 0..n) {
        val fine = vinylHash(i)
        val slow = 0.5f + 0.5f * sin(i * 0.23f + 1.7f * sin(i * 0.043f))
        val dark = (0.04f + 0.18f * fine * fine + 0.14f * slow).coerceAtMost(0.4f)
        stops += (from + (to - from) * i / n) to Color.Black.copy(alpha = dark)
    }
    stops += 1f to Color.Transparent
    return Brush.radialGradient(*stops.toTypedArray(), center = center, radius = radius)
}

private fun fineGrooves(center: Offset, periodPx: Float): Brush = Brush.radialGradient(
    0f to Color.Black.copy(alpha = 0f),
    0.5f to Color.Black.copy(alpha = 0.14f),
    1f to Color.Black.copy(alpha = 0f),
    center = center,
    radius = periodPx,
    tileMode = TileMode.Repeated,
)

private fun DrawScope.drawVinyl(center: Offset, radius: Float, label: Float) {
    val r = radius
    val runOut = (label + 0.055f).coerceAtMost(0.93f)
    val rimIn = 0.972f
    drawCircle(VinylBlack, r, center)

    val bandRadius = (runOut + rimIn) / 2f * r
    val band = Stroke(width = (rimIn - runOut) * r)
    drawCircle(sheenBrush(center, peak = 0.2f, power = 5.0, floorVal = 0.012f), bandRadius, center, style = band)
    drawCircle(grooveBands(center, r, runOut, rimIn, bandPx = 2.4.dp.toPx()), bandRadius, center, style = band)
    drawCircle(fineGrooves(center, max(3f, 1.2.dp.toPx())), bandRadius, center, style = band)

    val gap = max(1.5f, r * 0.0045f)
    for (g in VinylTrackGaps) {
        if (g < runOut + 0.02f || g > rimIn - 0.01f) continue
        drawCircle(Color.Black.copy(alpha = 0.42f), g * r, center, style = Stroke(gap))
        drawCircle(sheenBrush(center, peak = 0.16f, power = 140.0), g * r, center, style = Stroke(gap * 0.55f))
    }
    drawCircle(
        sheenBrush(center, peak = 0.06f, power = 90.0),
        (label + runOut) / 2f * r,
        center,
        style = Stroke((runOut - label) * r),
    )
    drawCircle(Color.Black.copy(alpha = 0.45f), runOut * r, center, style = Stroke(max(1f, r * 0.003f)))

    drawCircle(sheenBrush(center, peak = 0.07f, power = 5.0), (rimIn + 1f) / 2f * r, center, style = Stroke((1f - rimIn) * r))
    drawCircle(sheenBrush(center, peak = 0.32f, power = 12.0, floorVal = 0.04f), r * 0.991f, center, style = Stroke(max(1f, r * 0.0035f)))
    drawCircle(Color.Black.copy(alpha = 0.5f), r - 0.75f, center, style = Stroke(1.5f))
}

private fun DrawScope.drawArmBase(u: Float) {
    val left = (BaseCenterX - BaseHalfWidth) * u
    val top = BaseTop * u
    val width = BaseHalfWidth * 2f * u
    val height = (BaseBottom - BaseTop) * u
    val round = BaseHalfWidth * u
    for (i in 1..5) {
        val grow = u * 0.007f * i
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.075f),
            topLeft = Offset(left - grow + u * 0.008f, top - grow + u * 0.018f),
            size = Size(width + grow * 2f, height + grow * 2f),
            cornerRadius = CornerRadius(round + grow),
        )
    }
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFF1A1B1E), Color(0xFF0F1012), Color(0xFF0A0B0C)),
            start = Offset(left, top),
            end = Offset(left + width, top + height),
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(round),
    )
    val hair = max(1f, u * 0.0016f)
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.025f), Color.Transparent),
            start = Offset(left, top),
            end = Offset(left + width, top + height * 0.6f),
        ),
        topLeft = Offset(left + hair / 2f, top + hair / 2f),
        size = Size(width - hair, height - hair),
        cornerRadius = CornerRadius(round),
        style = Stroke(hair),
    )
}

private fun DrawScope.drawTonearm(pivot: Offset, degrees: Float, u: Float, silhouette: Boolean) {
    val hair = max(1f, u * 0.0014f)
    withTransform({
        translate(pivot.x, pivot.y)
        rotate(degrees, Offset.Zero)
    }) {
        val tubeHalf = 0.0145f * u
        val tubeFrom = 0.09f * u
        val tubeTo = (ArmLength - 0.05f) * u
        armCylinder(tubeFrom, tubeTo, tubeHalf, Aluminium, silhouette)
        if (!silhouette) {
            val ao = 0.022f * u
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Transparent,
                    startX = 0.1f * u,
                    endX = 0.1f * u + ao,
                ),
                topLeft = Offset(0.1f * u, -tubeHalf),
                size = Size(ao, tubeHalf * 2f),
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.5f),
                    startX = tubeTo - ao,
                    endX = tubeTo,
                ),
                topLeft = Offset(tubeTo - ao, -tubeHalf),
                size = Size(ao, tubeHalf * 2f),
            )
        }

        armCylinder((ArmLength - 0.055f) * u, (ArmLength + 0.004f) * u, 0.0175f * u, Anodised, silhouette, round = 0.003f * u)
        armCylinder(0.034f * u, 0.1f * u, 0.0188f * u, Anodised, silhouette, round = 0.003f * u)
        if (!silhouette) {
            for (x in floatArrayOf((ArmLength - 0.055f) * u, 0.1f * u)) {
                drawLine(Color.White.copy(alpha = 0.16f), Offset(x, -0.016f * u), Offset(x, 0.017f * u), strokeWidth = hair)
            }
        }

        armBox(-0.052f * u, -0.058f * u, 0.042f * u, 0.088f * u, corner = 0.012f * u, depth = 0.011f * u, MatteFinish, silhouette, hair)
        if (!silhouette) {
            drawLine(Color.Black.copy(alpha = 0.55f), Offset(-0.006f * u, -0.046f * u), Offset(-0.006f * u, 0.086f * u), strokeWidth = hair * 1.4f)
            drawLine(Color.White.copy(alpha = 0.07f), Offset(-0.009f * u, -0.046f * u), Offset(-0.009f * u, 0.086f * u), strokeWidth = hair)
        }
        armBox(-0.1f * u, -0.026f * u, -0.04f * u, 0.058f * u, corner = 0.01f * u, depth = 0.008f * u, CapFinish, silhouette, hair)
        if (!silhouette) {
            for (k in 1..3) {
                val x = (-0.092f + k * 0.012f) * u
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(x, -0.016f * u), Offset(x, 0.054f * u), strokeWidth = hair)
            }
        }

        withTransform({
            translate(ArmLength * u, 0f)
            rotate(ArmHeadBend, Offset.Zero)
        }) {
            drawLine(
                brush = if (silhouette) SolidColor(Color.Black) else Brush.linearGradient(
                    *FingerLift,
                    start = Offset(0.106f * u, 0f),
                    end = Offset(0.132f * u, 0f),
                ),
                start = Offset(0.112f * u, -0.024f * u),
                end = Offset(0.127f * u, -0.067f * u),
                strokeWidth = 0.0105f * u,
                cap = StrokeCap.Round,
            )
            armBox(-0.014f * u, -0.032f * u, ArmHeadLength * u, 0.032f * u, corner = 0.009f * u, depth = 0.008f * u, ShellFinish, silhouette, hair)
            if (!silhouette) {
                drawLine(Color.Black.copy(alpha = 0.5f), Offset(0.014f * u, -0.022f * u), Offset(0.014f * u, 0.03f * u), strokeWidth = hair)
                drawLine(Color.Black.copy(alpha = 0.6f), Offset(0.126f * u, 0.008f * u), Offset(0.126f * u, 0.026f * u), strokeWidth = hair * 1.6f)
            }
        }
    }
}

private fun DrawScope.armCylinder(
    from: Float,
    to: Float,
    half: Float,
    stops: Array<Pair<Float, Color>>,
    silhouette: Boolean,
    round: Float = 0f,
) {
    drawRoundRect(
        brush = if (silhouette) SolidColor(Color.Black) else Brush.verticalGradient(*stops, startY = -half, endY = half),
        topLeft = Offset(from, -half),
        size = Size(to - from, half * 2f),
        cornerRadius = CornerRadius(round),
    )
}

private fun DrawScope.armBox(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    corner: Float,
    depth: Float,
    finish: ArmFinish,
    silhouette: Boolean,
    hair: Float,
) {
    val radius = CornerRadius(corner)
    if (silhouette) {
        drawRoundRect(Color.Black, Offset(left, top), Size(right - left, bottom - top), radius)
        return
    }
    drawRoundRect(finish.side, Offset(left, top), Size(right - left, bottom - top), radius)
    val faceTopLeft = Offset(left, top + depth)
    val faceSize = Size(right - left - depth, bottom - top - depth)
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(finish.faceLit, finish.faceShade),
            start = Offset(left, bottom),
            end = Offset(right, top),
        ),
        topLeft = faceTopLeft,
        size = faceSize,
        cornerRadius = radius,
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f), Color.Transparent),
            start = Offset(left, bottom),
            end = Offset(right - depth, top + depth),
        ),
        topLeft = faceTopLeft + Offset(hair / 2f, hair / 2f),
        size = Size(faceSize.width - hair, faceSize.height - hair),
        cornerRadius = radius,
        style = Stroke(hair),
    )
}

private fun angleFor(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return StartDegrees
    val f = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    return StartDegrees + (EndDegrees - StartDegrees) * f
}

private fun msFor(degrees: Float, durationMs: Long): Long {
    val f = ((degrees - StartDegrees) / (EndDegrees - StartDegrees)).coerceIn(0f, 1f)
    return (durationMs * f).toLong()
}

private fun unitVec(degrees: Float): Offset {
    val r = rad(degrees)
    return Offset(cos(r), sin(r))
}

private fun degreesOf(p: Offset, pivot: Offset) = deg(atan2(p.y - pivot.y, p.x - pivot.x))

private fun onArm(p: Offset, pivot: Offset, degrees: Float, w: Float, slop: Float): Boolean {
    val u = unitVec(degrees)
    val joint = pivot + u * (w * ArmLength)
    val head = joint + unitVec(degrees + ArmHeadBend) * (w * ArmHeadLength * 0.5f)
    if (hypot(p.x - head.x, p.y - head.y) < w * ArmHeadLength * 0.5f + slop * 0.5f) return true
    val rel = p - pivot
    val along = rel.x * u.x + rel.y * u.y
    if (along < w * 0.12f || along > w * ArmLength) return false
    return abs(rel.y * u.x - rel.x * u.y) < slop
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

private fun DrawScope.drawTimeArc(
    pivot: Offset,
    degrees: Float,
    w: Float,
    alpha: Float,
    grow: Float,
    positionMs: Long,
    durationMs: Long,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val radius = w * ArcRadius
    val stroke = 5.dp.toPx()
    val topLeft = pivot - Offset(radius, radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val start = StartDegrees + StylusDegrees
    val reach = (EndDegrees - StartDegrees) * grow.coerceIn(0f, 1f)
    drawArc(
        color = Color.White.copy(alpha = 0.32f * alpha),
        startAngle = start,
        sweepAngle = reach.coerceAtLeast(0.01f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    drawArc(
        color = Color.White.copy(alpha = alpha),
        startAngle = start,
        sweepAngle = (degrees - StartDegrees).coerceIn(0.01f, reach.coerceAtLeast(0.01f)),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    if (durationMs <= 0L) return
    val shown = if (positionMs >= 0L) positionMs else msFor(degrees, durationMs)
    drawArcTimeLabel(formatTimeMs(shown), pivot, start - LabelGapDegrees, radius, alpha, measurer, labelStyle)
    val endAlpha = alpha * ((grow - 0.7f) / 0.3f).coerceIn(0f, 1f)
    if (endAlpha > 0.001f) {
        drawArcTimeLabel(formatTimeMs(durationMs), pivot, EndDegrees + StylusDegrees + LabelGapDegrees, radius, endAlpha, measurer, labelStyle)
    }
}

private fun DrawScope.drawArcTimeLabel(
    text: String,
    pivot: Offset,
    degrees: Float,
    radius: Float,
    alpha: Float,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    val layout = measurer.measure(text, style.copy(color = style.color.copy(alpha = alpha)))
    val at = pivot + unitVec(degrees) * radius
    rotate(degrees - 90f, at) {
        drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
    }
}

// =================================================================================================
// Live Clock & Mochy LyricsStagger (1:1 LyricsStagger.kt + LyricsGlowLine.kt)
// =================================================================================================

@Stable
private class TurntableClock(
    initialPositionMs: Long,
    initialDurationMs: Long,
) {
    var positionMs by mutableLongStateOf(initialPositionMs)
    var durationMs by mutableLongStateOf(initialDurationMs)
}

@Composable
private fun rememberTurntableClock(
    position: PlaybackPosition,
    isPlaying: Boolean,
    durationMs: Long,
): TurntableClock {
    val clock = remember { TurntableClock(position.positionMs, durationMs) }
    val currentPos by rememberUpdatedState(position)
    val currentDuration by rememberUpdatedState(durationMs)
    LaunchedEffect(position, isPlaying, durationMs) {
        clock.positionMs = currentPos.positionMs
        clock.durationMs = currentDuration
        if (!isPlaying) return@LaunchedEffect
        val anchorMs = currentPos.positionMs
        val anchorNanos = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                val elapsedMs = ((now - anchorNanos) / 1_000_000L).coerceAtLeast(0L)
                val next = anchorMs + elapsedMs
                clock.positionMs = if (currentDuration > 0L) next.coerceIn(0L, currentDuration) else next
            }
        }
    }
    return clock
}

private const val StaggerLagPerRowMs = 55f
private const val StaggerMaxRows = 9

@Stable
private class TurntableLyricsStagger(rowCount: Int) {
    private val lags = FloatArray(rowCount)
    private val velocities = FloatArray(rowCount)
    private val version = mutableIntStateOf(0)
    private val moving = mutableStateOf(false)
    var anchorRow = -1

    fun lagOf(row: Int): Float {
        version.intValue
        return if (row in lags.indices) lags[row] else 0f
    }

    fun holdBack(row: Int, px: Float) {
        if (row !in lags.indices) return
        lags[row] += px
        version.intValue++
        moving.value = true
    }

    suspend fun run() {
        while (true) {
            snapshotFlow { moving.value }.first { it }
            var lastNanos = 0L
            var still: Boolean
            do {
                still = withFrameNanos { now ->
                    val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.064f)
                    lastNanos = now
                    step(dt).also { version.intValue++ }
                }
            } while (still || lags.any { it != 0f })
            moving.value = false
        }
    }

    private fun step(dt: Float): Boolean {
        var any = false
        for (row in lags.indices) {
            val lag = lags[row]
            val v = velocities[row]
            if (lag == 0f && v == 0f) continue
            val k = (row - anchorRow).coerceIn(1, StaggerMaxRows)
            val omega = 1000f / (StaggerLagPerRowMs * k)
            val e = exp(-omega * dt)
            val tmp = (v + omega * lag) * dt
            val nextLag = (lag + tmp) * e
            val nextV = (v - omega * tmp) * e
            if (abs(nextLag) < 0.3f && abs(nextV) < 4f) {
                lags[row] = 0f
                velocities[row] = 0f
            } else {
                lags[row] = nextLag
                velocities[row] = nextV
                any = true
            }
        }
        return any
    }
}

private val LyricBlurStageRadii = floatArrayOf(0f, 5f, 12f)
private const val LyricBlurQuantStepPx = 0.5f
private val LyricBlurCache: Array<RenderEffect?> =
    arrayOfNulls((LyricBlurStageRadii.max() / LyricBlurQuantStepPx).toInt() + 2)

private fun lyricBlurEffectFor(radius: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radius <= 0.05f) return null
    val step = (radius / LyricBlurQuantStepPx).roundToInt().coerceIn(1, LyricBlurCache.lastIndex)
    LyricBlurCache[step]?.let { return it }
    val quantised = step * LyricBlurQuantStepPx
    return android.graphics.RenderEffect
        .createBlurEffect(quantised, quantised, Shader.TileMode.DECAL)
        .asComposeRenderEffect()
        .also { LyricBlurCache[step] = it }
}

private fun pausedSaturationFilter(saturation: Float): ColorFilter? {
    if (saturation >= 0.995f) return null
    val matrix = ColorMatrix().apply { setToSaturation(saturation.coerceIn(0f, 1f)) }
    return ColorFilter.colorMatrix(matrix)
}

// =================================================================================================
// Main 1:1 Mochy-Music Turntable Player Screen
// =================================================================================================

@Composable
fun TurntablePlayerScreen(
    song: Song,
    queue: List<Song>,
    queueIndex: Int,
    isPlaying: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    isLiked: Boolean,
    lyrics: List<LyricLine>,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenSongMenu: () -> Unit,
    onOpenQueue: () -> Unit,
    onDismiss: () -> Unit,
    isExpanded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val clock = rememberTurntableClock(position, isPlaying, durationMs)

    val syncedLines = remember(lyrics) {
        lyrics.filter { it.text.isNotBlank() && !it.isGap }
    }

    var menuOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }

    LaunchedEffect(isExpanded) {
        if (!isExpanded) {
            menuOpen = false
            lyricsOpen = false
        }
    }

    PlayerBackHandler(enabled = isExpanded && (menuOpen || lyricsOpen)) {
        when {
            menuOpen -> menuOpen = false
            lyricsOpen -> lyricsOpen = false
        }
    }

    // Queue neighbors for 1:1 horizontal spinning disc carousel
    val prevSong = remember(queue, queueIndex) {
        queue.getOrNull(queueIndex - 1)?.takeIf { it.videoId != song.videoId }
    }
    val nextSong = remember(queue, queueIndex) {
        queue.getOrNull(queueIndex + 1)?.takeIf { it.videoId != song.videoId }
    }

    // Horizontal disc carousel progress: 0f = current disc, +1f = swiped toward next, -1f = toward previous
    val swipeOffset = remember { Animatable(0f) }
    var swipeDragging by remember { mutableStateOf(false) }
    var swipeSettleJob by remember { mutableStateOf<Job?>(null) }

    // Reset carousel cleanly whenever the active track changes
    LaunchedEffect(song.videoId) {
        swipeSettleJob?.cancel()
        swipeOffset.snapTo(0f)
    }

    // Continuous vinyl spin (26 deg/sec while playing & visible)
    val spinAngle = remember { mutableFloatStateOf(0f) }
    val lastFrameNanos = remember { mutableLongStateOf(0L) }
    val spinning = isPlaying && isExpanded
    LaunchedEffect(spinning) {
        if (!spinning) {
            lastFrameNanos.longValue = 0L
            return@LaunchedEffect
        }
        while (isActive) {
            withInfiniteAnimationFrameNanos { now ->
                val prev = lastFrameNanos.longValue
                lastFrameNanos.longValue = now
                if (prev != 0L) {
                    val dt = (now - prev) / 1_000_000_000f
                    spinAngle.floatValue = (spinAngle.floatValue + SpinDegreesPerSecond * dt).mod(360f)
                }
            }
        }
    }

    // Gentle desaturation when paused (matches Mochy DiscCover saturationProvider)
    val labelSaturation by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.72f,
        animationSpec = tween(420),
        label = "vinylSaturation",
    )

    // Blurred artwork backdrops (current + swiping neighbor for smooth crossfade)
    val currentBlur = rememberFullArtworkBlurImage(imageUrl = song.thumbnailUrl, prepare = true)
    val nextBlur = rememberFullArtworkBlurImage(imageUrl = nextSong?.thumbnailUrl, prepare = nextSong != null)
    val prevBlur = rememberFullArtworkBlurImage(imageUrl = prevSong?.thumbnailUrl, prepare = prevSong != null)

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isWide = configuration.screenWidthDp >= 500

    // Current active lyric line for bottom card preview
    val activeLyricIndex by remember(syncedLines) {
        derivedStateOf {
            if (syncedLines.isEmpty()) -1
            else {
                val pos = clock.positionMs
                var idx = -1
                for (i in syncedLines.indices) {
                    if (syncedLines[i].timeMs <= pos) idx = i else break
                }
                idx
            }
        }
    }
    val currentLyricPreview = syncedLines.getOrNull(activeLyricIndex)?.text
        ?: syncedLines.firstOrNull()?.text

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(lyricsOpen) {
                if (lyricsOpen) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragAccum += dragAmount },
                    onDragEnd = {
                        if (verticalDragAccum < -110f) {
                            lyricsOpen = true
                        } else if (verticalDragAccum > 150f) {
                            onDismiss()
                        }
                        verticalDragAccum = 0f
                    },
                    onDragCancel = { verticalDragAccum = 0f },
                )
            }
            .pointerInput(song.videoId, prevSong?.videoId, nextSong?.videoId, lyricsOpen) {
                if (lyricsOpen) return@pointerInput
                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                detectHorizontalDragGestures(
                    onDragStart = {
                        swipeSettleJob?.cancel()
                        swipeDragging = true
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val delta = -dragAmount / widthPx
                        val raw = swipeOffset.value + delta
                        val clamped = when {
                            raw > 0f && nextSong == null -> (raw * 0.30f).coerceAtMost(0.32f)
                            raw < 0f && prevSong == null -> (raw * 0.30f).coerceAtLeast(-0.32f)
                            else -> raw.coerceIn(-1.15f, 1.15f)
                        }
                        scope.launch { swipeOffset.snapTo(clamped) }
                    },
                    onDragEnd = {
                        swipeDragging = false
                        val cur = swipeOffset.value
                        swipeSettleJob = scope.launch {
                            when {
                                cur > 0.32f && nextSong != null -> {
                                    swipeOffset.animateTo(
                                        1f,
                                        spring(dampingRatio = 1f, stiffness = 324f),
                                    )
                                    onNext()
                                }
                                cur < -0.32f && prevSong != null -> {
                                    swipeOffset.animateTo(
                                        -1f,
                                        spring(dampingRatio = 1f, stiffness = 324f),
                                    )
                                    onPrevious()
                                }
                                else -> {
                                    swipeOffset.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.88f, stiffness = 380f),
                                    )
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        swipeDragging = false
                        swipeSettleJob = scope.launch {
                            swipeOffset.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 380f))
                        }
                    },
                )
            },
    ) {
        // 1. Ambient blurred artwork backdrop crossfading with swiped neighbor discs
        FullArtworkBlurBackdrop(currentBlur, Modifier.fillMaxSize())
        val swipeVal = swipeOffset.value
        if (swipeVal > 0.01f && nextSong != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = swipeVal.coerceIn(0f, 1f) }) {
                FullArtworkBlurBackdrop(nextBlur, Modifier.fillMaxSize())
            }
        } else if (swipeVal < -0.01f && prevSong != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = (-swipeVal).coerceIn(0f, 1f) }) {
                FullArtworkBlurBackdrop(prevBlur, Modifier.fillMaxSize())
            }
        }
        // Subtle dark atmospheric veil matching Mochy's Flagship/Turntable backdrop contrast
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.16f),
                        0.55f to Color.Black.copy(alpha = 0.38f),
                        1f to Color.Black.copy(alpha = 0.78f),
                    ),
                ),
        )

        // 2. Turntable Stage: Arm Base + Spinning Vinyl Disc Carousel + Interactive Tonearm
        val stageAlpha by animateFloatAsState(
            targetValue = if (lyricsOpen) 0f else 1f,
            animationSpec = tween(260),
            label = "turntableStageAlpha",
        )
        if (stageAlpha > 0.01f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = stageAlpha },
            ) {
                val stageWidthDp = if (isWide) {
                    min(maxWidth.value * 0.58f, maxHeight.value * 0.70f).dp
                } else {
                    maxWidth
                }
                val stageModifier = if (isWide) {
                    val leftOff = ((maxWidth.value / 2f) - (RecordCenterX * stageWidthDp.value)).dp
                    Modifier
                        .offset(x = leftOff)
                        .padding(top = max(statusTop.value + 16f, 36f).dp)
                        .width(stageWidthDp)
                        .fillMaxHeight()
                } else {
                    Modifier.fillMaxSize()
                }

                Box(modifier = stageModifier) {
                    // Arm slab behind the record
                    Spacer(Modifier.fillMaxSize().drawBehind { drawArmBase(size.width) })

                    // Horizontal disc spacing so adjacent discs sit cleanly past screen edges at rest
                    val boxW = with(density) { stageWidthDp.toPx() }
                    val centerX = boxW * RecordCenterX
                    val radiusPx = boxW * RecordRadius
                    val discSpacingPx = max(boxW - centerX + radiusPx, centerX + radiusPx) + boxW * 0.08f

                    // Render prev / current / next vinyl discs sliding smoothly under the lifted arm
                    if (prevSong != null && swipeOffset.value < -0.002f) {
                        key(prevSong.videoId) {
                            VinylDiscLayer(
                                artworkUrl = prevSong.thumbnailUrl,
                                rotationProvider = { spinAngle.floatValue },
                                saturationProvider = { labelSaturation },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = (-1f - swipeOffset.value) * discSpacingPx
                                    },
                            )
                        }
                    }

                    key(song.videoId) {
                        VinylDiscLayer(
                            artworkUrl = song.thumbnailUrl,
                            rotationProvider = { spinAngle.floatValue },
                            saturationProvider = { labelSaturation },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = -swipeOffset.value * discSpacingPx
                                },
                        )
                    }

                    if (nextSong != null && swipeOffset.value > 0.002f) {
                        key(nextSong.videoId) {
                            VinylDiscLayer(
                                artworkUrl = nextSong.thumbnailUrl,
                                rotationProvider = { spinAngle.floatValue },
                                saturationProvider = { labelSaturation },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = (1f - swipeOffset.value) * discSpacingPx
                                    },
                            )
                        }
                    }

                    // Interactive Tonearm + Shadow + Curved Time Arc over the spinning disc
                    TurntableTonearmOverlay(
                        songId = song.videoId,
                        isPlaying = isPlaying,
                        active = isExpanded && !lyricsOpen,
                        clock = clock,
                        awayProvider = { abs(swipeOffset.value) },
                        onSeekMs = onSeekMs,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // 3. Turntable Controls (right vertical pills + bottom-left chevron + sliding title/artist)
        if (stageAlpha > 0.01f) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = stageAlpha }
                    .padding(bottom = navBottom + 66.dp),
            ) {
                if (isWide) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TurntableSideMargin),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            TurntableChevronButton(
                                open = menuOpen,
                                onClick = { menuOpen = !menuOpen },
                            )
                            Spacer(Modifier.width(14.dp))
                            TurntableSlidingTitleBlock(
                                song = song,
                                prevSong = prevSong,
                                nextSong = nextSong,
                                swipeOffsetProvider = { swipeOffset.value },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        TurntablePillStack(
                            isLiked = isLiked,
                            isPlaying = isPlaying,
                            onToggleLike = onToggleLike,
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(TurntablePillGap),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TurntableSideMargin),
                    ) {
                        TurntablePillStack(
                            isLiked = isLiked,
                            isPlaying = isPlaying,
                            onToggleLike = onToggleLike,
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            modifier = Modifier.align(Alignment.End),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TurntableChevronButton(
                                open = menuOpen,
                                onClick = { menuOpen = !menuOpen },
                            )
                            Spacer(Modifier.width(14.dp))
                            TurntableSlidingTitleBlock(
                                song = song,
                                prevSong = prevSong,
                                nextSong = nextSong,
                                swipeOffsetProvider = { swipeOffset.value },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // 4. Bottom Lyrics Peek Card (1:1 PlayerBottomCardStack look: tap or swipe up for full lyrics)
            TurntableBottomLyricsCard(
                lyricText = currentLyricPreview,
                hasLyrics = syncedLines.isNotEmpty(),
                onOpenLyrics = { lyricsOpen = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = stageAlpha }
                    .padding(horizontal = 20.dp)
                    .padding(bottom = navBottom),
            )
        }

        // 5. Chevron Floating Quick Menu (Queue, Shuffle, Repeat, Lyrics, Song Menu)
        AnimatedVisibility(
            visible = menuOpen && !lyricsOpen,
            enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.88f, transformOrigin = TransformOrigin(0f, 1f)),
            exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.90f, transformOrigin = TransformOrigin(0f, 1f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = TurntableSideMargin, bottom = navBottom + 126.dp),
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF141518).copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TurntableMenuActionRow(
                    icon = Icons.Rounded.FormatQuote,
                    label = "Lyrics",
                    active = syncedLines.isNotEmpty(),
                    onClick = {
                        menuOpen = false
                        lyricsOpen = true
                    },
                )
                TurntableMenuActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    label = "Up Next",
                    active = false,
                    onClick = {
                        menuOpen = false
                        onOpenQueue()
                    },
                )
                TurntableMenuActionRow(
                    icon = Icons.Rounded.Shuffle,
                    label = if (shuffleEnabled) "Shuffle On" else "Shuffle",
                    active = shuffleEnabled,
                    onClick = {
                        onToggleShuffle()
                        menuOpen = false
                    },
                )
                TurntableMenuActionRow(
                    icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    label = when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> "Repeat One"
                        Player.REPEAT_MODE_ALL -> "Repeat All"
                        else -> "Repeat Off"
                    },
                    active = repeatMode != Player.REPEAT_MODE_OFF,
                    onClick = {
                        onCycleRepeat()
                        menuOpen = false
                    },
                )
                TurntableMenuActionRow(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "More Options",
                    active = false,
                    modifier = Modifier.menuAnchor(),
                    onClick = {
                        menuOpen = false
                        onOpenSongMenu()
                    },
                )
            }
        }

        // 6. Full-Screen 1:1 Mochy Scrollable Lyrics Overlay with Stagger + Progressive Blur + Karaoke Sweep
        AnimatedVisibility(
            visible = lyricsOpen,
            enter = fadeIn(tween(260)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                initialOffsetY = { it / 5 },
            ),
            exit = fadeOut(tween(180)) + slideOutVertically(
                animationSpec = tween(220),
                targetOffsetY = { it / 5 },
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            TurntableLyricsPage(
                song = song,
                lines = syncedLines,
                clock = clock,
                isPlaying = isPlaying,
                spinAngleProvider = { spinAngle.floatValue },
                onSeekMs = onSeekMs,
                onPlayPause = onPlayPause,
                onClose = { lyricsOpen = false },
                statusTop = statusTop,
                navBottom = navBottom,
            )
        }
    }
}

// =================================================================================================
// Spinning Vinyl Disc Layer (1:1 DiscCover.kt)
// =================================================================================================

@Composable
private fun VinylDiscLayer(
    artworkUrl: String?,
    rotationProvider: () -> Float,
    saturationProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val boxSide = maxWidth.value
        val discSide = boxSide * RecordDiameter
        val discLeft = maxWidth.value * RecordCenterX - discSide / 2f
        val discTop = maxWidth.value * RecordCenterYByWidth - discSide / 2f
        val discLeftPx = with(density) { discLeft.dp.toPx() }
        val discTopPx = with(density) { discTop.dp.toPx() }

        val platterModifier = Modifier
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .requiredSize(discSide.dp)
            .offset { IntOffset(discLeftPx.toInt(), discTopPx.toInt()) }

        // Soft drop shadow lifting the vinyl off the deck
        Canvas(modifier = platterModifier) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.86f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Transparent,
                    center = center + Offset(0f, r * 0.035f),
                    radius = r * 1.09f,
                ),
                radius = r * 1.09f,
                center = center + Offset(0f, r * 0.035f),
            )
        }

        // Cached static vinyl texture (grooves, sheen, track gaps, rim) in its own offscreen layer
        Canvas(
            modifier = platterModifier.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            },
        ) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawVinyl(center, r, RecordArtFraction)
        }

        // Spinning circular artwork label
        val labelSide = (discSide * RecordArtFraction).dp
        Box(
            modifier = platterModifier.graphicsLayer {
                rotationZ = rotationProvider()
            },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(labelSide)
                    .clip(CircleShape)
                    .background(LabelFallback),
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                colorFilter = pausedSaturationFilter(saturationProvider())
                            },
                    )
                }
            }
        }

        // Still paper lighting & edge vignette over the turning label
        Canvas(modifier = platterModifier) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val labelR = r * RecordArtFraction
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.White.copy(alpha = 0.10f),
                    1f to Color.Transparent,
                    center = center + Offset(-labelR * 0.35f, -labelR * 0.45f),
                    radius = labelR * 1.1f,
                ),
                radius = labelR,
                center = center,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    0.82f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.45f),
                    center = center,
                    radius = labelR,
                ),
                radius = labelR,
                center = center,
            )
        }
    }
}

// =================================================================================================
// Interactive Tonearm + Shadow + Curved Time Arc (1:1 TurntableArm.kt)
// =================================================================================================

@Composable
private fun TurntableTonearmOverlay(
    songId: String,
    isPlaying: Boolean,
    active: Boolean,
    clock: TurntableClock,
    awayProvider: () -> Float,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val angle = remember { Animatable(StartDegrees) }
    val held = remember { Animatable(0f) }
    val dragging = remember { booleanArrayOf(false) }
    val scrubMs = remember { mutableLongStateOf(-1L) }
    val peek = remember { Animatable(0f) }
    val peekGrow = remember { Animatable(0f) }

    val currentDuration by rememberUpdatedState(clock.durationMs)
    val currentOnSeek by rememberUpdatedState(onSeekMs)

    // Peek the curved time arc for 3s when a track starts playing
    LaunchedEffect(songId, isPlaying, active) {
        if (!active || !isPlaying) return@LaunchedEffect
        if (peek.value < 0.05f) peekGrow.snapTo(0f)
        launch { peek.animateTo(1f, tween(240)) }
        peekGrow.animateTo(1f, tween(760, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
        delay(PeekMs - 760L)
        peek.animateTo(0f, tween(420))
    }

    // Track song progress smoothly with the tonearm
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        snapshotFlow { clock.positionMs to clock.durationMs }.collect { (pos, dur) ->
            if (dragging[0]) return@collect
            val target = angleFor(pos, dur)
            if (abs(target - angle.value) > 1.5f) {
                launch { angle.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 120f)) }
            } else if (!angle.isRunning) {
                angle.snapTo(target)
            }
        }
    }

    val measurer = rememberTextMeasurer(cacheSize = 16)
    val labelStyle = remember {
        TextStyle(
            fontFamily = SFProDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = Color.White,
        )
    }

    val softShadow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val shadowBlur = remember(density, softShadow) {
        if (softShadow) with(density) { BlurEffect(5.dp.toPx(), 5.dp.toPx(), TileMode.Clamp) } else null
    }

    fun GraphicsLayerScope.turnAboutPivot(degrees: Float) {
        transformOrigin = TransformOrigin(PivotX, if (size.height > 0f) PivotY * size.width / size.height else 0f)
        rotationZ = degrees - StartDegrees
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            val grabPx = 26.dp.toPx()
            awaitEachGesture {
                val w = size.width.toFloat()
                val pivot = Offset(w * PivotX, w * PivotY)
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!onArm(down.position, pivot, angle.value, w, grabPx)) return@awaitEachGesture
                val dur = currentDuration.takeIf { it > 0L } ?: return@awaitEachGesture
                down.consume()
                dragging[0] = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch { angle.stop() }
                scope.launch { held.animateTo(1f, tween(180)) }
                val grabbed = angle.value - degreesOf(down.position, pivot)
                var lastTick = -1L
                scrubMs.longValue = msFor(angle.value, dur)

                drag(down.id) { change ->
                    change.consume()
                    val next = (degreesOf(change.position, pivot) + grabbed).coerceIn(StartDegrees, EndDegrees)
                    scope.launch { angle.snapTo(next) }
                    val ms = msFor(next, dur)
                    scrubMs.longValue = ms
                    val tick = ms / 10_000L
                    if (tick != lastTick) {
                        if (lastTick >= 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastTick = tick
                    }
                }

                currentOnSeek(scrubMs.longValue.coerceIn(0L, dur))
                dragging[0] = false
                scope.launch {
                    delay(450)
                    held.animateTo(0f, tween(320))
                    if (!dragging[0]) scrubMs.longValue = -1L
                }
            }
        },
    ) {
        // Tonearm drop shadow on the record
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    turnAboutPivot(angle.value)
                    val lift = max(held.value, (awayProvider() * 2.5f).coerceAtMost(0.6f))
                    val shift = size.width * (0.012f + 0.024f * lift)
                    translationX = shift * 0.55f
                    translationY = shift * 1.1f
                    alpha = (if (softShadow) 0.8f else 0.42f) - 0.2f * lift
                    renderEffect = shadowBlur
                }
                .drawBehind {
                    drawTonearm(Offset(size.width * PivotX, size.width * PivotY), StartDegrees, size.width, silhouette = true)
                },
        )

        // Tonearm hardware body
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    turnAboutPivot(angle.value)
                    val s = 1f + 0.012f * max(held.value, (awayProvider() * 2.5f).coerceAtMost(0.6f))
                    scaleX = s
                    scaleY = s
                }
                .drawBehind {
                    drawTonearm(Offset(size.width * PivotX, size.width * PivotY), StartDegrees, size.width, silhouette = false)
                },
        )

        // Curved Time Arc around the stylus path
        Spacer(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val lift = max(held.value, peek.value)
                    if (lift > 0.001f) {
                        drawTimeArc(
                            pivot = Offset(size.width * PivotX, size.width * PivotY),
                            degrees = angle.value,
                            w = size.width,
                            alpha = lift,
                            grow = if (held.value >= peek.value) 1f else peekGrow.value,
                            positionMs = scrubMs.longValue,
                            durationMs = currentDuration,
                            measurer = measurer,
                            labelStyle = labelStyle,
                        )
                    }
                },
        )
    }
}

// =================================================================================================
// 1:1 Turntable Controls (TurntableControls.kt)
// =================================================================================================

@Composable
private fun TurntablePillStack(
    isLiked: Boolean,
    isPlaying: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(TurntablePillGap),
        modifier = modifier,
    ) {
        TurntablePillButton(
            icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            tint = if (isLiked) Color.White else Color.White.copy(alpha = 0.85f),
            iconSize = 20.dp,
            onClick = onToggleLike,
        )
        TurntablePillButton(
            icon = Icons.Rounded.SkipPrevious,
            tint = Color.White,
            iconSize = 24.dp,
            onClick = onPrevious,
        )
        TurntablePillButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            tint = Color.White,
            iconSize = 24.dp,
            onClick = onPlayPause,
        )
        TurntablePillButton(
            icon = Icons.Rounded.SkipNext,
            tint = Color.White,
            iconSize = 24.dp,
            onClick = onNext,
        )
    }
}

@Composable
private fun TurntablePillButton(
    icon: ImageVector,
    tint: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 720f),
        label = "turntablePillPress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(TurntablePillWidth, TurntablePillHeight)
            .clip(RoundedCornerShape(50))
            .background(TurntablePillFill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { scaleX = scale; scaleY = scale },
        )
    }
}

@Composable
private fun TurntableChevronButton(
    open: Boolean,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "ttChevron",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 720f),
        label = "ttChevronPress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(TurntableChevronSize)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(CircleShape)
                .background(TurntablePillFill),
        ) {
            Icon(
                imageVector = Icons.Rounded.ExpandLess,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
private fun TurntableSlidingTitleBlock(
    song: Song,
    prevSong: Song?,
    nextSong: Song?,
    swipeOffsetProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        val offset = swipeOffsetProvider()
        val shownSong = when {
            offset > 0.5f && nextSong != null -> nextSong
            offset < -0.5f && prevSong != null -> prevSong
            else -> song
        }
        val textAlpha = (1f - abs(offset * 1.4f)).coerceIn(0.35f, 1f)
        Column(
            modifier = Modifier.graphicsLayer {
                translationX = -offset * 48f
                alpha = textAlpha
            },
        ) {
            Text(
                text = shownSong.title,
                style = TextStyle(
                    fontFamily = SFProDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.035).em,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = shownSong.artist,
                style = TextStyle(
                    fontFamily = SFProDisplay,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                ),
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TurntableMenuActionRow(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .width(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = SFProDisplay,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =================================================================================================
// 1:1 Bottom Lyrics Peek Card (PlayerBottomCardStack.kt look)
// =================================================================================================

@Composable
private fun TurntableBottomLyricsCard(
    lyricText: String?,
    hasLyrics: Boolean,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(cardShape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.15.dp, Color.White.copy(alpha = 0.11f), cardShape)
            .clickable(onClick = onOpenLyrics)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (hasLyrics) 0.82f else 0.45f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = lyricText ?: "Lyrics",
                style = TextStyle(
                    fontFamily = SFProDisplay,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                ),
                color = Color.White.copy(alpha = if (hasLyrics) 0.88f else 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ExpandLess,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// =================================================================================================
// 1:1 Mochy Scrollable Lyrics Page (LyricsStagger + Progressive Blur + Word-Synced Glow Sweep)
// =================================================================================================

@Composable
private fun TurntableLyricsPage(
    song: Song,
    lines: List<LyricLine>,
    clock: TurntableClock,
    isPlaying: Boolean,
    spinAngleProvider: () -> Float,
    onSeekMs: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
    statusTop: androidx.compose.ui.unit.Dp,
    navBottom: androidx.compose.ui.unit.Dp,
) {
    val listState = rememberLazyListState()
    val stagger = remember(lines.size) { TurntableLyricsStagger(lines.size) }
    LaunchedEffect(stagger) { stagger.run() }

    val activeIndex by remember(lines) {
        derivedStateOf {
            if (lines.isEmpty()) -1
            else {
                val pos = clock.positionMs
                var idx = -1
                for (i in lines.indices) {
                    if (lines[i].timeMs <= pos) idx = i else break
                }
                idx
            }
        }
    }

    // Track manual user scroll so distant blur clears instantaneously while browsing
    var userScrolling by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolling = true
        } else {
            delay(2200L)
            userScrolling = false
        }
    }

    // Auto-scroll active line into view + drive 1:1 Mochy LyricsStagger follow-through
    var previousActive by remember(song.videoId) { mutableIntStateOf(-1) }
    LaunchedEffect(activeIndex, userScrolling) {
        if (activeIndex < 0 || userScrolling) return@LaunchedEffect
        val jumpedForward = previousActive >= 0 && activeIndex > previousActive
        previousActive = activeIndex
        if (jumpedForward) {
            stagger.anchorRow = activeIndex
            for (r in (activeIndex + 1)..min(activeIndex + StaggerMaxRows, lines.lastIndex)) {
                stagger.holdBack(r, 42f)
            }
        }
        runCatching {
            listState.animateScrollToItem(index = activeIndex, scrollOffset = -220)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(top = statusTop + 10.dp),
    ) {
        // Compact header with miniature spinning vinyl disc + title + play/pause + close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { rotationZ = spinAngleProvider() }
                    .clip(CircleShape)
                    .background(VinylBlack)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(28.dp).clip(CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = TextStyle(fontFamily = SFProDisplay, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = TextStyle(fontFamily = SFProDisplay, fontWeight = FontWeight.Medium, fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(TurntablePillFill)
                    .clickable(onClick = onPlayPause),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(TurntablePillFill)
                    .clickable(onClick = onClose),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (lines.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No synced lyrics available",
                    style = TextStyle(fontFamily = SFProDisplay, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                    color = Color.White.copy(alpha = 0.5f),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 36.dp, bottom = navBottom + 140.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(lines, key = { idx, line -> "${line.timeMs}_$idx" }) { index, line ->
                    val isActive = index == activeIndex
                    val isPast = activeIndex >= 0 && index < activeIndex
                    val distance = if (activeIndex < 0) 0 else abs(index - activeIndex)
                    val blurStage = when {
                        userScrolling || isActive || activeIndex < 0 -> 0
                        distance == 1 -> 1
                        else -> 2
                    }
                    TurntableLyricRow(
                        line = line,
                        isActive = isActive,
                        isPast = isPast,
                        blurStage = blurStage,
                        positionProvider = { clock.positionMs },
                        staggerLagProvider = { stagger.lagOf(index) },
                        onClick = { onSeekMs(line.timeMs) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TurntableLyricRow(
    line: LyricLine,
    isActive: Boolean,
    isPast: Boolean,
    blurStage: Int,
    positionProvider: () -> Long,
    staggerLagProvider: () -> Float,
    onClick: () -> Unit,
) {
    val targetScale = when {
        isActive -> 1.06f
        isPast -> 0.93f
        else -> 0.98f
    }
    val targetAlpha = when {
        isActive -> 1f
        isPast -> 0.24f
        else -> 0.50f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f),
        label = "lyricScale",
    )
    val lineAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(260),
        label = "lyricAlpha",
    )
    val waitingDrop by animateFloatAsState(
        targetValue = if (isActive) 0f else 3f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "lyricDrop",
    )
    val blurRadius by animateFloatAsState(
        targetValue = LyricBlurStageRadii[blurStage.coerceIn(0, LyricBlurStageRadii.lastIndex)],
        animationSpec = tween(280),
        label = "lyricBlur",
    )

    val align = when (line.alignment) {
        LyricAlignment.End -> TextAlign.End
        else -> TextAlign.Start
    }
    val originX = if (line.alignment == LyricAlignment.End) 1f else 0f

    val annotated = if (isActive && line.isWordSynced) {
        val pos = positionProvider()
        buildAnnotatedString {
            line.words.forEachIndexed { idx, word ->
                val sungChars = word.charsSungAt(pos).roundToInt().coerceIn(0, word.text.length)
                val sungPart = word.text.substring(0, sungChars)
                val unsungPart = word.text.substring(sungChars)
                if (sungPart.isNotEmpty()) {
                    withStyle(SpanStyle(color = Color.White)) { append(sungPart) }
                }
                if (unsungPart.isNotEmpty()) {
                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f))) { append(unsungPart) }
                }
                if (idx < line.words.lastIndex) append(" ")
            }
        }
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = staggerLagProvider() + waitingDrop.dp.toPx()
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(originX, 0.5f)
                alpha = lineAlpha
                renderEffect = lyricBlurEffectFor(blurRadius)
            }
            .padding(horizontal = 24.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        val textStyle = TextStyle(
            fontFamily = SFProDisplay,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            textAlign = align,
        )
        if (annotated != null) {
            Text(
                text = annotated,
                style = textStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                text = line.text,
                style = textStyle,
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// =================================================================================================
// Mini Preview for Settings -> Appearance -> Player Theme
// =================================================================================================

@Composable
fun TurntableMiniPreview(
    currentSong: Song? = null,
    modifier: Modifier = Modifier,
) {
    val spinAngle = remember { mutableFloatStateOf(0f) }
    val lastNanos = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (isActive) {
            withInfiniteAnimationFrameNanos { now ->
                val prev = lastNanos.longValue
                lastNanos.longValue = now
                if (prev != 0L) {
                    val dt = (now - prev) / 1_000_000_000f
                    spinAngle.floatValue = (spinAngle.floatValue + 22f * dt).mod(360f)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .width(126.dp)
            .height(176.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1D1E24), Color(0xFF0E0F12)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
    ) {
        // Miniature Turntable arm base + spinning vinyl + tonearm
        Spacer(Modifier.fillMaxSize().drawBehind { drawArmBase(size.width) })
        VinylDiscLayer(
            artworkUrl = currentSong?.thumbnailUrl,
            rotationProvider = { spinAngle.floatValue },
            saturationProvider = { 1f },
            modifier = Modifier.fillMaxSize(),
        )
        Spacer(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawTonearm(
                        pivot = Offset(size.width * PivotX, size.width * PivotY),
                        degrees = (StartDegrees + EndDegrees) * 0.45f,
                        u = size.width,
                        silhouette = false,
                    )
                },
        )
        // Mini vertical pills on bottom-right
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 28.dp),
        ) {
            repeat(3) {
                Box(
                    Modifier
                        .size(width = 18.dp, height = 11.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f)),
                )
            }
        }
        // Mini title + bottom lyrics card peek
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
        )
    }
}
