package com.music.storm.ui.player

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.music.storm.data.lyrics.LyricLine
import kotlinx.coroutines.delay
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class LyricShaderWord(
    val charStart: Int,
    val charEnd: Int,
    val startMs: Long,
    val endMs: Long,
)

private object LyricShaderTuning {
    const val RiseCompleteAt = 0.85f
    const val LetterRiseShare = 0.55f
    const val LetterRiseLeadChars = 0.5f
    const val LetterRiseSpanChars = 2.5f
    const val LetterSwellLeadChars = 0.6f
    const val LetterSwellSpanChars = 3.4f
    const val SwellAttackFraction = 0.30f
    const val SwellReleaseFraction = 0.55f
    const val RiseFollowSec = 0.16f
    const val SwellFollowSec = 0.22f
    const val SwellTailCharsPerSec = 5f
    const val BloomFollowSec = 0.18f
    const val RiseDistanceEm = 0.14f
    const val SwellScale = 0.055f
    const val NearGapMs = 80L
    const val WordReachFraction = 0.86f
    const val SpaceShare = 0.15f
    const val MaxSpaceShareMs = 150f
    const val MaxTravelMs = 450L
    const val HoldMinMs = 420f
    const val HoldRangeMs = 680f
    const val GlowSpanChars = 5.2f
    const val SweepFeatherEm = 0.52f
    const val GlowRadiusEm = 0.44f
    const val GlowMaxBleedShare = 0.82f
    const val GlowAlphaScale = 0.36f
    const val ParticleCount = 3
    const val ParticleSpeed = 0.55f
    const val ParticleRiseEm = 1.0f
    const val BleedXDp = 36
    const val BleedYDp = 36
    const val NoLigatures = "liga 0, clig 0"
}

private fun lyricSmoothstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun lyricDampedStep(
    values: FloatArray,
    vels: FloatArray,
    i: Int,
    target: Float,
    followSec: Float,
    dt: Float,
) {
    val w = 4f / followSec.coerceAtLeast(0.02f)
    val x0 = values[i] - target
    val v0 = vels[i]
    val e = exp(-w * dt)
    val k = v0 + w * x0
    values[i] = target + (x0 + k * dt) * e
    vels[i] = (v0 - w * k * dt) * e
}

private class LyricHeadOut {
    var head = 0f
    var sung = 0f
}

private fun computeLyricHead(words: List<LyricShaderWord>, pos: Long, out: LyricHeadOut) {
    val first = words[0]
    if (pos < first.startMs) {
        out.head = first.charStart.toFloat()
        out.sung = 0f
        return
    }
    var lo = 0
    var hi = words.lastIndex
    while (lo < hi) {
        val mid = (lo + hi + 1) ushr 1
        if (words[mid].startMs <= pos) lo = mid else hi = mid - 1
    }
    val w = words[lo]
    val nx = words.getOrNull(lo + 1)
    val dur = (w.endMs - w.startMs).coerceAtLeast(1L)
    val gap = if (nx != null) nx.startMs - w.endMs else Long.MAX_VALUE
    val share = if (nx != null && gap < LyricShaderTuning.NearGapMs) {
        min(dur.toFloat() * LyricShaderTuning.SpaceShare, LyricShaderTuning.MaxSpaceShareMs)
    } else 0f
    val effEnd = max(w.endMs - share.toLong(), w.startMs + 1)

    if (pos < effEnd) {
        val frac = (pos - w.startMs).toFloat() /
            ((effEnd - w.startMs).toFloat() * LyricShaderTuning.WordReachFraction)
        out.head = w.charStart + (w.charEnd - w.charStart) * frac.coerceIn(0f, 1f)
        out.sung = 1f
        return
    }
    if (nx == null) {
        out.head = w.charEnd.toFloat()
        out.sung = if (pos < effEnd + 400L) 0.6f else 0f
        return
    }
    val travelStart = max(effEnd, nx.startMs - LyricShaderTuning.MaxTravelMs)
    val through = ((pos - travelStart).toFloat() /
        (nx.startMs - travelStart).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    out.head = w.charEnd + (nx.charStart - w.charEnd) * lyricSmoothstep(through)
    out.sung = if (gap > 1500L) 0.2f else 0.5f
}

private class LyricShaderLayout(
    val result: TextLayoutResult,
    val count: Int,
    val charIndex: IntArray,
    val charLen: IntArray,
    val wordIndex: IntArray,
    val left: FloatArray,
    val top: FloatArray,
    val right: FloatArray,
    val bottom: FloatArray,
    val glyphY: FloatArray,
    val rtl: BooleanArray,
    val glyphs: Array<TextLayoutResult>,
)

private fun isCursiveScript(ch: Char): Boolean {
    if (ch.code < 0x0590) return false
    val script = Character.UnicodeScript.of(ch.code)
    return script == Character.UnicodeScript.ARABIC ||
        script == Character.UnicodeScript.SYRIAC
}

private fun buildLyricShaderLayout(
    result: TextLayoutResult,
    measurer: TextMeasurer,
    style: TextStyle,
    words: List<LyricShaderWord>,
): LyricShaderLayout {
    val text = result.layoutInput.text.text
    val wordOf = IntArray(text.length) { -1 }
    words.forEachIndexed { wi, w ->
        for (c in w.charStart.coerceAtLeast(0) until w.charEnd.coerceAtMost(text.length)) {
            wordOf[c] = wi
        }
    }
    val starts = ArrayList<Int>()
    val ends = ArrayList<Int>()
    val bi = BreakIterator.getCharacterInstance()
    bi.setText(text)
    var cs = bi.first()
    var ce = bi.next()
    while (ce != BreakIterator.DONE) {
        if (!text[cs].isWhitespace()) {
            val joinsPrevious = starts.isNotEmpty() &&
                ends[ends.size - 1] == cs &&
                isCursiveScript(text[cs]) &&
                isCursiveScript(text[starts[starts.size - 1]])
            if (joinsPrevious) {
                ends[ends.size - 1] = ce
            } else {
                starts.add(cs)
                ends.add(ce)
            }
        }
        cs = ce
        ce = bi.next()
    }
    val n = starts.size
    val charIndex = IntArray(n)
    val charLen = IntArray(n)
    val wordIndex = IntArray(n)
    val l = FloatArray(n)
    val t = FloatArray(n)
    val r = FloatArray(n)
    val b = FloatArray(n)
    val gy = FloatArray(n)
    val rtl = BooleanArray(n)
    val glyphs = ArrayList<TextLayoutResult>(n)
    for (k in 0 until n) {
        val c = starts[k]
        val e = ends[k]
        val line = result.getLineForOffset(c)
        val first = result.getBoundingBox(c)
        var bl = first.left
        var bt = first.top
        var br = first.right
        var bb = first.bottom
        for (o in c + 1 until e) {
            val bx = result.getBoundingBox(o)
            if (bx.right - bx.left <= 0f) continue
            if (bx.left < bl) bl = bx.left
            if (bx.right > br) br = bx.right
            if (bx.top < bt) bt = bx.top
            if (bx.bottom > bb) bb = bx.bottom
        }
        val g = measurer.measure(
            AnnotatedString(text.substring(c, e)),
            style = style,
            softWrap = false,
            maxLines = 1,
        )
        charIndex[k] = c
        charLen[k] = (e - c).coerceAtLeast(1)
        wordIndex[k] = wordOf[c]
        l[k] = bl
        t[k] = bt
        r[k] = br
        b[k] = bb
        gy[k] = result.getLineBaseline(line) - g.firstBaseline
        rtl[k] = result.getBidiRunDirection(c) == ResolvedTextDirection.Rtl
        glyphs.add(g)
    }
    return LyricShaderLayout(
        result, n, charIndex, charLen, wordIndex, l, t, r, b, gy, rtl, glyphs.toTypedArray(),
    )
}

private class LyricShaderRuntime {
    var layout: LyricShaderLayout? = null
    var stepLayout: LyricShaderLayout? = null
    var measuredW = -1
    var fontPx = 0f
    var rise = FloatArray(0)
    var riseVel = FloatArray(0)
    var swell = FloatArray(0)
    var swellVel = FloatArray(0)
    val bloomA = FloatArray(1)
    val bloomV = FloatArray(1)
    var head = 0f
    var words: List<LyricShaderWord> = emptyList()
    var timeSec = 0f
    var lastPos = Long.MIN_VALUE
    var idle = -1
    var tick by mutableLongStateOf(0L)
    private val out = LyricHeadOut()

    fun step(lay: LyricShaderLayout, words: List<LyricShaderWord>, pos: Long, dt: Float, snapIn: Boolean) {
        var snap = snapIn
        this.words = words
        val n = lay.count
        if (rise.size != n) {
            rise = FloatArray(n)
            riseVel = FloatArray(n)
            swell = FloatArray(n)
            swellVel = FloatArray(n)
            snap = true
        }
        computeLyricHead(words, pos, out)
        val h = out.head
        head = h
        val step = dt.coerceIn(0.001f, 0.05f)
        timeSec += step
        for (l in 0 until n) {
            val wi = lay.wordIndex[l]
            var riseTarget = 1f
            var swellTarget = 0f
            if (wi >= 0) {
                val w = words[wi]
                val c = lay.charIndex[l].toFloat()
                val through = (h - w.charStart) / (w.charEnd - w.charStart).coerceAtLeast(1).toFloat()
                val wordRise = lyricSmoothstep(through / LyricShaderTuning.RiseCompleteAt)
                val letterRise = if (h >= w.charEnd) 1f else {
                    lyricSmoothstep((h - c + LyricShaderTuning.LetterRiseLeadChars) / LyricShaderTuning.LetterRiseSpanChars)
                }
                riseTarget = wordRise + (letterRise - wordRise) * LyricShaderTuning.LetterRiseShare
                val hold = lyricSmoothstep(((w.endMs - w.startMs) - LyricShaderTuning.HoldMinMs) / LyricShaderTuning.HoldRangeMs)
                val tail = if (pos > w.endMs) (pos - w.endMs) / 1000f * LyricShaderTuning.SwellTailCharsPerSec else 0f
                val sw = (h - c + LyricShaderTuning.LetterSwellLeadChars + tail) / LyricShaderTuning.LetterSwellSpanChars
                swellTarget = hold *
                    lyricSmoothstep(sw / LyricShaderTuning.SwellAttackFraction) *
                    lyricSmoothstep((1f - sw) / LyricShaderTuning.SwellReleaseFraction)
            }
            if (pos < words.first().startMs) swellTarget = 0f
            if (snap) {
                rise[l] = riseTarget
                riseVel[l] = 0f
                swell[l] = swellTarget
                swellVel[l] = 0f
            } else {
                lyricDampedStep(rise, riseVel, l, riseTarget, LyricShaderTuning.RiseFollowSec, step)
                lyricDampedStep(swell, swellVel, l, swellTarget, LyricShaderTuning.SwellFollowSec, step)
            }
        }
        if (snap) {
            bloomA[0] = out.sung
            bloomV[0] = 0f
        } else {
            lyricDampedStep(bloomA, bloomV, 0, out.sung, LyricShaderTuning.BloomFollowSec, step)
        }
    }
}

internal fun LyricLine.toShaderWords(): List<LyricShaderWord> {
    val spans = wordSpans
    val out = ArrayList<LyricShaderWord>(spans.size)
    for (i in spans.indices) {
        val span = spans[i]
        val word = words[i]
        val end = (span.last + 1).coerceAtMost(text.length)
        if (span.first >= end) continue
        out.add(LyricShaderWord(span.first, end, word.startMs, maxOf(word.startMs + 1L, word.endMs)))
    }
    return out
}

/**
 * Apple Music style per-glyph glow, spring rise, held-word swell, plusLighter blend,
 * and smoothstep karaoke sweep adapted from Zenith's MotionLyricLine.
 */
@Composable
internal fun AppleMusicShaderLyricLine(
    line: LyricLine,
    positionProvider: () -> Long,
    style: TextStyle,
    inactiveColor: Color,
    activeColor: Color,
    modifier: Modifier = Modifier,
    sparkle: Boolean = true,
) {
    val words = remember(line) { line.toShaderWords() }
    val text = line.text
    if (words.isEmpty() || text.isEmpty()) {
        BasicText(text = text, modifier = modifier, style = style.copy(color = inactiveColor))
        return
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val cursive = remember(text) { text.any(::isCursiveScript) }
    val motionStyle = remember(style, cursive) {
        style.copy(
            fontFeatureSettings = if (cursive) style.fontFeatureSettings else LyricShaderTuning.NoLigatures,
            letterSpacing = if (cursive) 0.sp else style.letterSpacing,
            color = Color.Unspecified,
            textMotion = TextMotion.Animated,
        )
    }
    val rt = remember(text, words, motionStyle) { LyricShaderRuntime() }

    LaunchedEffect(rt, words) {
        var last = -1L
        val firstMs = words.first().startMs
        val lastMs = words.last().endMs
        while (true) {
            val lay = rt.layout
            if (lay == null) {
                delay(50)
                continue
            }
            val pos = positionProvider()
            val inRange = pos >= firstMs - 600L && pos <= lastMs + 1500L
            if (!inRange) {
                val s = if (pos < firstMs) 1 else 2
                if (rt.idle != s || rt.stepLayout !== lay) {
                    rt.step(lay, words, pos, 0f, true)
                    rt.idle = s
                    rt.stepLayout = lay
                    rt.tick++
                }
                last = -1L
                rt.lastPos = Long.MIN_VALUE
                delay(100)
                continue
            }
            rt.idle = 0
            withFrameNanos { now ->
                val p = positionProvider()
                val dt = if (last < 0) 0.016f else (now - last) / 1_000_000_000f
                last = now
                val jump = rt.lastPos != Long.MIN_VALUE && abs(p - rt.lastPos) > 1200L
                rt.step(lay, words, p, dt, jump || rt.stepLayout !== lay)
                rt.stepLayout = lay
                rt.lastPos = p
                rt.tick++
            }
        }
    }

    val bleedX = with(density) { LyricShaderTuning.BleedXDp.dp.roundToPx() }
    val bleedY = with(density) { LyricShaderTuning.BleedYDp.dp.roundToPx() }

    Spacer(
        modifier
            .layout { measurable, c ->
                val maxW = if (c.hasBoundedWidth) c.maxWidth else Constraints.Infinity
                val res = measurer.measure(
                    AnnotatedString(text),
                    style = motionStyle,
                    constraints = Constraints(maxWidth = maxW),
                )
                if (rt.layout == null || rt.measuredW != maxW) {
                    rt.measuredW = maxW
                    rt.fontPx = if (motionStyle.fontSize.isSpecified) motionStyle.fontSize.toPx() else 18.sp.toPx()
                    rt.layout = buildLyricShaderLayout(res, measurer, motionStyle, words)
                }
                val w = res.size.width
                val h = res.size.height
                val p = measurable.measure(Constraints.fixed(w + 2 * bleedX, h + 2 * bleedY))
                layout(w, h) { p.place(-bleedX, -bleedY) }
            }
            .graphicsLayer { clip = false }
            .drawBehind {
                val lay = rt.layout ?: return@drawBehind
                if (rt.tick < 0) return@drawBehind
                translate(bleedX.toFloat(), bleedY.toFloat()) {
                    drawAppleMusicGlyphs(lay, rt, inactiveColor, activeColor, sparkle)
                }
            },
    )
}

private fun lyricHash01(n: Int): Float {
    var x = n * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65535f
}

private fun DrawScope.drawLyricSparkles(
    i: Int,
    cx: Float,
    top: Float,
    w: Float,
    rt: LyricShaderRuntime,
    color: Color,
    sw: Float,
) {
    val fp = rt.fontPx
    for (k in 0 until LyricShaderTuning.ParticleCount) {
        val seed = i * 31 + k * 17
        val phase = (rt.timeSec * LyricShaderTuning.ParticleSpeed + lyricHash01(seed)) % 1f
        val px = cx + (lyricHash01(seed + 7) - 0.5f) * (w + fp * 0.5f)
        val py = top + fp * 0.2f - phase * fp * LyricShaderTuning.ParticleRiseEm
        val a = sin(PI * phase).toFloat() * sw
        val rad = fp * 0.028f * (0.6f + lyricHash01(seed + 13))
        drawCircle(color, rad * 2.6f, Offset(px, py), alpha = (a * 0.14f).coerceIn(0f, 1f))
        drawCircle(color, rad, Offset(px, py), alpha = (a * 0.78f).coerceIn(0f, 1f))
    }
}

private fun DrawScope.drawAppleMusicGlyphs(
    lay: LyricShaderLayout,
    rt: LyricShaderRuntime,
    inactive: Color,
    active: Color,
    sparkle: Boolean,
) {
    val riseDist = rt.fontPx * LyricShaderTuning.RiseDistanceEm
    val glowR = rt.fontPx * LyricShaderTuning.GlowRadiusEm
    val glowMaxR = minOf(LyricShaderTuning.BleedXDp, LyricShaderTuning.BleedYDp).dp.toPx() *
        LyricShaderTuning.GlowMaxBleedShare

    // Per-glyph radial halo bloom behind the singing head
    for (i in 0 until lay.count) {
        if (i >= rt.rise.size) break
        val swc = rt.swell[i].coerceIn(0f, 1f)
        val prox = 1f - lyricSmoothstep(abs(rt.head - lay.charIndex[i] - 1f) / LyricShaderTuning.GlowSpanChars)
        val a = (rt.bloomA[0] * prox * (0.38f + 0.62f * swc) * LyricShaderTuning.GlowAlphaScale).coerceIn(0f, 1f)
        if (a < 0.004f) continue
        val cx = (lay.left[i] + lay.right[i]) * 0.5f
        val cy = (lay.top[i] + lay.bottom[i]) * 0.5f + (1f - rt.rise[i]) * riseDist
        val rad = minOf(glowR * (1f + 0.18f * swc), glowMaxR)
        drawCircle(
            brush = Brush.radialGradient(
                0f to active.copy(alpha = a),
                0.45f to active.copy(alpha = a * 0.48f),
                1f to active.copy(alpha = 0f),
                center = Offset(cx, cy),
                radius = rad,
            ),
            radius = rad,
            center = Offset(cx, cy),
        )
    }

    for (i in 0 until lay.count) {
        if (i >= rt.rise.size) break
        val l = lay.left[i]
        val r = lay.right[i]
        val w = r - l
        val sw = rt.swell[i]
        val dy = (1f - rt.rise[i]) * riseDist
        val s = 1f + LyricShaderTuning.SwellScale * sw
        val pivot = Offset(l + w * 0.5f, (lay.top[i] + lay.bottom[i]) * 0.5f)
        val g = lay.glyphs[i]
        val tl = Offset(l, lay.glyphY[i])
        val dist = (rt.head - lay.charIndex[i]) / lay.charLen[i]
        val wIdx = lay.wordIndex[i]
        val wordDone = wIdx >= 0 && wIdx < rt.words.size && rt.head >= rt.words[wIdx].charEnd - 0.001f

        withTransform({
            translate(0f, dy)
            scale(s, s, pivot)
        }) {
            if (isCursiveScript(lay.result.layoutInput.text.text[lay.charIndex[i]])) {
                val pad = rt.fontPx * 0.5f
                drawIntoCanvas { canvas ->
                    val layerPaint = Paint().apply { blendMode = BlendMode.Plus }
                    canvas.saveLayer(
                        Rect(tl.x - pad, tl.y - pad, tl.x + g.size.width + pad, tl.y + g.size.height + pad),
                        layerPaint,
                    )
                    drawText(g, color = inactive, topLeft = tl)
                    canvas.restore()
                }
            } else {
                drawText(g, color = inactive, topLeft = tl, blendMode = BlendMode.Plus)
            }
            val feather = (rt.fontPx * LyricShaderTuning.SweepFeatherEm).coerceAtLeast(1f)
            val rtl = lay.rtl[i]
            val hx = if (rtl) w - dist * w else dist * w
            val front = feather * 0.6f
            val back = feather * 0.4f
            val waiting = rt.words.isNotEmpty() && rt.head <= rt.words.first().charStart + 0.001f
            val reached = !waiting && (if (rtl) hx - front < w else hx + front > 0f)
            val settled = !waiting && (if (rtl) hx + back <= 0f else hx - back >= w)
            if (settled || wordDone) {
                drawText(g, color = active, topLeft = tl)
            } else if (reached) {
                val x0 = if (rtl) hx + back else hx - back
                val x1 = if (rtl) hx - front else hx + front
                val sweepBrush = Brush.horizontalGradient(
                    0f to active,
                    0.30f to active.copy(alpha = 0.96f),
                    0.55f to active.copy(alpha = 0.72f),
                    0.78f to active.copy(alpha = 0.30f),
                    0.92f to active.copy(alpha = 0.07f),
                    1f to active.copy(alpha = 0f),
                    startX = x0,
                    endX = x1,
                )
                drawText(g, brush = sweepBrush, topLeft = tl)
            }
        }
        if (sw > 0.01f && sparkle) {
            drawLyricSparkles(i, l + w * 0.5f, lay.top[i] + dy, w, rt, active, lyricSmoothstep(sw / 0.35f))
        }
    }
}
