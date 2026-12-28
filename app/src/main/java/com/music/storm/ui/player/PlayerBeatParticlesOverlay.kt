package com.music.storm.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.media3.common.util.UnstableApi
import com.music.storm.playback.PlaybackPosition
import com.music.storm.playback.audio.AudioSpectrum
import com.music.storm.playback.audio.LiveAudioSpectrum
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_BEAT_PARTICLES = 140
private const val SPECTRUM_BANDS = AudioSpectrum.Bands

private class BeatParticlePool {
    val x = FloatArray(MAX_BEAT_PARTICLES)       // normalized 0..1
    val y = FloatArray(MAX_BEAT_PARTICLES)       // normalized 0..1
    val vx = FloatArray(MAX_BEAT_PARTICLES)      // base drift velocity
    val vy = FloatArray(MAX_BEAT_PARTICLES)      // base drift velocity
    val kickVx = FloatArray(MAX_BEAT_PARTICLES)  // beat impulse velocity X
    val kickVy = FloatArray(MAX_BEAT_PARTICLES)  // beat impulse velocity Y
    val baseRadius = FloatArray(MAX_BEAT_PARTICLES)
    val phase = FloatArray(MAX_BEAT_PARTICLES)
    val depth = FloatArray(MAX_BEAT_PARTICLES)   // 0.35..1.0 parallax tier
    val tintMix = FloatArray(MAX_BEAT_PARTICLES) // 0 = white, 1 = accent tint
    val energy = FloatArray(MAX_BEAT_PARTICLES)  // per-particle beat flash/scale
    val bandIdx = IntArray(MAX_BEAT_PARTICLES)   // assigned frequency band for individual bounce
    val bands = FloatArray(SPECTRUM_BANDS)

    var prevBass = 0f
    var prevMid = 0f
    var avgBass = 0.12f
    var avgMid = 0.10f
    var beatKick = 0f
    var snareKick = 0f
    var smoothBass = 0f
    var smoothTreble = 0f
    var elapsedSec = 0f
    var beatCooldown = 0f
    var initialized = false

    fun ensureInit() {
        if (initialized) return
        initialized = true
        val rng = Random(42079)
        for (i in 0 until MAX_BEAT_PARTICLES) {
            resetParticle(i, rng, randomY = true)
        }
    }

    private fun resetParticle(i: Int, rng: Random, randomY: Boolean) {
        val d = 0.35f + rng.nextFloat() * 0.65f
        depth[i] = d
        x[i] = rng.nextFloat()
        y[i] = if (randomY) rng.nextFloat() else 1.03f + rng.nextFloat() * 0.12f
        vx[i] = (rng.nextFloat() - 0.5f) * 0.032f * d
        vy[i] = -(0.045f + rng.nextFloat() * 0.085f) * d
        kickVx[i] = 0f
        kickVy[i] = 0f
        baseRadius[i] = (2.1f + rng.nextFloat() * 4.8f) * d
        phase[i] = rng.nextFloat() * (2f * PI.toFloat())
        tintMix[i] = rng.nextFloat()
        energy[i] = 0f
        bandIdx[i] = rng.nextInt(0, 24)
    }

    @UnstableApi
    fun step(
        dt: Float,
        isPlaying: Boolean,
        livePositionMs: Long,
        sensitivity: Float,
        intensity: Float,
        speedScale: Float,
        activeCount: Int,
    ) {
        ensureInit()
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        elapsedSec += safeDt
        if (beatCooldown > 0f) beatCooldown = (beatCooldown - safeDt).coerceAtLeast(0f)

        val spectrum = LiveAudioSpectrum.instance
        val heard = isPlaying && (spectrum.read(livePositionMs, bands) || spectrum.readLatest(bands))

        val rawBass: Float
        val rawMid: Float
        val rawTreble: Float
        if (heard) {
            // Sub-bass & punchy kick (45 Hz .. ~220 Hz)
            var bSum = 0f
            var bPeak = 0f
            for (k in 0..7) {
                val v = bands[k]
                bSum += v
                if (v > bPeak) bPeak = v
            }
            rawBass = (bSum / 8f) * 0.55f + bPeak * 0.45f

            // Snare & vocal body (~220 Hz .. ~2 kHz)
            var mSum = 0f
            for (k in 8..20) mSum += bands[k]
            rawMid = mSum / 13f

            // Hi-hats & air (~2 kHz .. ~12 kHz)
            var tSum = 0f
            for (k in 21..35) tSum += bands[k]
            rawTreble = tSum / 15f
        } else {
            rawBass = 0f
            rawMid = 0f
            rawTreble = 0f
        }

        // Slow-tracking EMA baseline so transients stand out sharply above the average loudness
        val baseAdapt = (1.35f * safeDt).coerceIn(0f, 0.25f)
        avgBass += (rawBass - avgBass) * baseAdapt
        avgMid += (rawMid - avgMid) * baseAdapt

        // Positive spectral flux (instantaneous rise in kick / snare energy)
        val bassFlux = (rawBass - prevBass).coerceAtLeast(0f)
        val midFlux = (rawMid - prevMid).coerceAtLeast(0f)
        prevBass = rawBass
        prevMid = rawMid

        val overBaseline = (rawBass - avgBass * 1.04f).coerceAtLeast(0f)
        val kickSignal = ((bassFlux * 4.8f + overBaseline * 3.4f) * sensitivity).coerceIn(0f, 2.4f)
        val snareSignal = ((midFlux * 3.6f + (rawMid - avgMid * 1.08f).coerceAtLeast(0f) * 2.4f) * sensitivity)
            .coerceIn(0f, 1.8f)

        // Trigger a real physical velocity impulse across particles on a punchy beat hit
        val isHardBeat = heard && kickSignal > 0.34f && beatCooldown <= 0f
        if (isHardBeat) {
            beatCooldown = 0.11f // ~540 BPM cap so double-kicks still register cleanly
            val impulse = (kickSignal * 0.42f * intensity).coerceIn(0.08f, 1.45f)
            for (i in 0 until activeCount) {
                val d = depth[i]
                val dx = x[i] - 0.5f
                val dy = y[i] - 0.55f
                val dist = hypot(dx, dy).coerceAtLeast(0.08f)
                // Radial burst outward + strong upward beat surge
                val burstX = (dx / dist) * impulse * 0.42f * d
                val burstY = ((dy / dist) * 0.24f - 0.78f) * impulse * d
                kickVx[i] = (kickVx[i] + burstX).coerceIn(-0.95f, 0.95f)
                kickVy[i] = (kickVy[i] + burstY).coerceIn(-1.45f, 0.65f)
            }
        }

        // Instant attack, crisp exponential decay for visual pulse
        beatKick = if (kickSignal > beatKick) {
            kickSignal
        } else {
            beatKick * exp(-8.5f * safeDt)
        }
        snareKick = if (snareSignal > snareKick) {
            snareSignal
        } else {
            snareKick * exp(-10f * safeDt)
        }
        smoothBass += (rawBass - smoothBass) * (12f * safeDt).coerceIn(0f, 1f)
        smoothTreble += (rawTreble - smoothTreble) * (12f * safeDt).coerceIn(0f, 1f)

        val drag = exp(-4.8f * safeDt)
        val motionMul = if (isPlaying) {
            speedScale * (0.75f + smoothBass * 1.6f * intensity + beatKick * 1.85f * intensity)
        } else {
            speedScale * 0.18f
        }
        val rng = Random((elapsedSec * 1000f).toInt() xor activeCount)

        for (i in 0 until activeCount) {
            val d = depth[i]
            val bandEnergy = if (heard) bands[bandIdx[i]] else 0f
            val sway = sin(elapsedSec * (1.2f + d * 1.1f) + phase[i]) * (0.028f + smoothTreble * 0.055f * intensity) * d

            // Apply damped beat kick velocity + continuous bass-reactive drift
            kickVx[i] *= drag
            kickVy[i] *= drag

            val totalVx = (vx[i] + sway) * motionMul + kickVx[i] * speedScale
            val totalVy = vy[i] * motionMul + kickVy[i] * speedScale

            x[i] += totalVx * safeDt
            y[i] += totalVy * safeDt

            val targetE = (
                beatKick * (0.65f + 0.55f * d) * intensity +
                    snareKick * 0.35f * intensity +
                    bandEnergy * 0.55f * sensitivity * intensity
                ).coerceIn(0f, 2.2f)
            val eRate = if (targetE > energy[i]) 26f else 7.5f
            energy[i] += (targetE - energy[i]) * (eRate * safeDt).coerceIn(0f, 1f)

            // Wrap seamlessly if pushed out of bounds
            if (y[i] < -0.08f || y[i] > 1.16f || x[i] < -0.08f || x[i] > 1.08f) {
                resetParticle(i, rng, randomY = false)
            }
        }
    }
}

/**
 * Real-time FFT beat-reactive floating particles drawn over the Now Playing player.
 * Uses a live 60fps interpolated playback clock locked to [LiveAudioSpectrum] so every
 * kick drum, bass drop, and snare visibly drives particle velocity, radial burst, and size.
 */
@UnstableApi
@Composable
fun PlayerBeatParticlesOverlay(
    isPlaying: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    accentColor: Color,
    sensitivity: Float,
    intensity: Float,
    amount: Float,
    sizeScale: Float,
    speedScale: Float,
    glowEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val pool = remember { BeatParticlePool() }
    val playingState by rememberUpdatedState(isPlaying)
    val durationState by rememberUpdatedState(durationMs)
    val sensState by rememberUpdatedState(sensitivity.coerceIn(0.3f, 2.5f))
    val intensityState by rememberUpdatedState(intensity.coerceIn(0.2f, 2.5f))
    val sizeState by rememberUpdatedState(sizeScale.coerceIn(0.5f, 2.0f))
    val speedState by rememberUpdatedState(speedScale.coerceIn(0.3f, 2.5f))
    val glowState by rememberUpdatedState(glowEnabled)
    val activeCount = (48f * amount.coerceIn(0.25f, 2.0f)).toInt().coerceIn(12, MAX_BEAT_PARTICLES)
    val countState by rememberUpdatedState(activeCount)

    // Maintain a live frame-interpolated playback clock matching PosterClock so
    // LiveAudioSpectrum.read() never receives a stale anchor timestamp.
    val anchorPosMs = remember { mutableLongStateOf(position.positionMs) }
    val anchorNanos = remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(position, isPlaying) {
        anchorPosMs.longValue = position.positionMs
        anchorNanos.longValue = System.nanoTime()
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        var lastNanos = -1L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos < 0L) 0.016f else (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                val livePosMs = if (playingState) {
                    val elapsedMs = ((System.nanoTime() - anchorNanos.longValue) / 1_000_000L).coerceAtLeast(0L)
                    val next = anchorPosMs.longValue + elapsedMs
                    val dur = durationState
                    if (dur > 0L) next.coerceAtMost(dur) else next
                } else {
                    anchorPosMs.longValue
                }
                pool.step(
                    dt = dt,
                    isPlaying = playingState,
                    livePositionMs = livePosMs,
                    sensitivity = sensState,
                    intensity = intensityState,
                    speedScale = speedState,
                    activeCount = countState,
                )
                frameTick = now
            }
        }
    }

    val softTint = remember(accentColor) {
        Color(
            red = (accentColor.red * 0.55f + 0.45f).coerceIn(0f, 1f),
            green = (accentColor.green * 0.55f + 0.45f).coerceIn(0f, 1f),
            blue = (accentColor.blue * 0.55f + 0.45f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (frameTick == 0L) return@Canvas
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val densityScale = density
        val n = countState
        val szMul = sizeState
        val drawGlow = glowState

        for (i in 0 until n) {
            val px = pool.x[i] * w
            val py = pool.y[i] * h
            val edgeFade = when {
                pool.y[i] < 0.08f -> (pool.y[i] / 0.08f).coerceIn(0f, 1f)
                pool.y[i] > 0.92f -> ((1.04f - pool.y[i]) / 0.12f).coerceIn(0f, 1f)
                else -> 1f
            }
            if (edgeFade <= 0.01f) continue

            val e = pool.energy[i]
            val shimmer = 0.80f + 0.20f * cos(pool.elapsedSec * 2.5f + pool.phase[i])
            val radiusPx = pool.baseRadius[i] * densityScale * szMul * (1f + e * 0.65f)
            val baseAlpha = (0.26f + 0.36f * pool.depth[i] + e * 0.36f).coerceIn(0f, 0.96f) *
                edgeFade * shimmer

            val particleColor = if (pool.tintMix[i] > 0.45f) softTint else Color.White

            if (drawGlow) {
                val haloRadius = radiusPx * (2.6f + e * 1.15f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to particleColor.copy(alpha = (baseAlpha * 0.52f).coerceIn(0f, 1f)),
                        0.45f to particleColor.copy(alpha = (baseAlpha * 0.18f).coerceIn(0f, 1f)),
                        1f to Color.Transparent,
                        center = Offset(px, py),
                        radius = haloRadius,
                    ),
                    radius = haloRadius,
                    center = Offset(px, py),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = Color.White.copy(alpha = (baseAlpha * 0.88f).coerceIn(0f, 1f)),
                    radius = radiusPx * 0.52f,
                    center = Offset(px, py),
                    blendMode = BlendMode.Plus,
                )
            } else {
                // Crisp, clean solid dot without any outer glow halo
                drawCircle(
                    color = particleColor.copy(alpha = (baseAlpha * 0.92f).coerceIn(0f, 1f)),
                    radius = radiusPx * 0.58f,
                    center = Offset(px, py),
                )
            }
        }
    }
}
