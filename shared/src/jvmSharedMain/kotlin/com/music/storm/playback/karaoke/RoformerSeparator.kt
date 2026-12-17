package com.music.storm.playback.karaoke

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.music.storm.playback.smart.AnalysisLog
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin ONNX Runtime driver for BS-RoFormer / Mel-Band RoFormer vocal separation,
 * ported 1:1 from `santiquiroz/port-bs-roformer-onnx` (`driver/stft.py` + `driver/pipeline.py`).
 *
 * Contract (`mel_band_roformer_kim_T801.onnx`, MIT):
 * - Audio: 44.1 kHz stereo, 8.00 s chunks (`CHUNK_SAMPLES = 352_800`).
 * - STFT: `n_fft = 2048`, `hop_length = 441`, periodic Hann window, center reflect-padded,
 *   unnormalized (`normalized = False`), yielding `BINS = 1025`, `FRAMES = 801`.
 * - Input tensor `spec`: `[1, 2050, 801, 2]` float32 (channel interleaved inside frequency).
 * - Output tensor `mask`: `[1, 1, 2050, 801, 2]` float32 (complex vocal mask).
 * - Post: `vocal = spec * mask`, DC bin zeroed, instrumental residual = `spec - vocal`.
 *
 * Outputs are mapped onto [StemSeparator.Stems] (VOCALS = vocal share, DRUMS/BASS/OTHER =
 * equal split of instrumental share) so [StemCut] applies ultra-clean voice-only separation
 * with zero extra audio latency or pipeline changes.
 */
class RoformerSeparator(
    private val modelPath: () -> String,
    private val threadsProvider: () -> Int = { 2 },
    private val lowMemoryProvider: () -> Boolean = { true },
) {
    @Volatile private var session: OrtSession? = null
    @Volatile private var openedThreads: Int = -1
    @Volatile private var openedLowMemory: Boolean = true
    private val lock = Any()

    private fun session(): OrtSession? {
        val desiredThreads = threadsProvider().coerceIn(1, 8)
        val desiredLowMemory = lowMemoryProvider()
        val existing = session
        if (existing != null && openedThreads == desiredThreads && openedLowMemory == desiredLowMemory) {
            return existing
        }
        synchronized(lock) {
            val current = session
            if (current != null && openedThreads == desiredThreads && openedLowMemory == desiredLowMemory) {
                return current
            }
            if (current != null) {
                runCatching { current.close() }
                session = null
            }
            return runCatching {
                val path = File(modelPath()).absolutePath
                // For the ~931 MB Mel-Band RoFormer graph on mobile, BASIC_OPT avoids
                // ALL_OPT's extra initializer duplication & peak-RAM spikes while keeping
                // fast fused execution; fall back to NO_OPT if BASIC_OPT hits any limit.
                runCatching { open(path, OrtSession.SessionOptions.OptLevel.BASIC_OPT, desiredThreads, desiredLowMemory) }
                    .recoverCatching {
                        AnalysisLog.warn("RoFormer failed at BASIC_OPT; retrying at NO_OPT", it)
                        open(path, OrtSession.SessionOptions.OptLevel.NO_OPT, desiredThreads, true)
                    }
                    .getOrThrow()
                    .also {
                        openedThreads = desiredThreads
                        openedLowMemory = desiredLowMemory
                        session = it
                    }
            }.onFailure { AnalysisLog.warn("RoFormer ONNX session unavailable", it) }.getOrNull()
        }
    }

    private fun open(
        path: String,
        level: OrtSession.SessionOptions.OptLevel,
        numThreads: Int,
        lowMemory: Boolean,
    ): OrtSession {
        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(numThreads)
            if (numThreads > 1) {
                runCatching { setInterOpNumThreads(minOf(2, numThreads)) }
            }
            setOptimizationLevel(level)
            // Always disable CPU arena & memory pattern optimization on the 931 MB model
            // so Android never double-allocates weight buffers during session creation.
            setCPUArenaAllocator(false)
            setMemoryPatternOptimization(false)
            runCatching { addConfigEntry("session.set_denormal_as_zero", "1") }
            if (lowMemory) {
                runCatching { addConfigEntry("session.use_env_allocators", "1") }
            }
        }
        return OrtEnvironment.getEnvironment().createSession(path, options)
    }

    fun close() {
        synchronized(lock) {
            runCatching { session?.close() }
            session = null
        }
    }

    /**
     * Separates planar stereo audio at 44.1 kHz (up to [CHUNK_SAMPLES]) into vocal vs
     * instrumental power shares mapped onto [StemSeparator.Stems].
     */
    fun separate(left: FloatArray, right: FloatArray): StemSeparator.Result? {
        require(left.size == right.size && left.size in 1..CHUNK_SAMPLES)
        val active = session() ?: return null
        val started = System.currentTimeMillis()
        return runCatching {
            val totalFloats = FREQ_CH * FRAMES * 2
            val inputBuf = ByteBuffer.allocateDirect(totalFloats * Float.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
            val spec = inputBuf.asFloatBuffer()

            // Fill [1, F*C, T, 2] with channel interleaved inside frequency: idx = ((bin * 2 + ch) * FRAMES + frame) * 2
            stftChannel(left, 0, spec)
            stftChannel(right, 1, spec)

            val shape = longArrayOf(1, FREQ_CH.toLong(), FRAMES.toLong(), 2)
            val inputName = active.inputNames.firstOrNull() ?: "spec"
            OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), inputBuf.asFloatBuffer(), shape).use { tensor ->
                active.run(mapOf(inputName to tensor)).use { outputs ->
                    val mask = (outputs.get(0) as OnnxTensor).floatBuffer
                    val outFrames = (left.size - 1) / StemSeparator.HOP + 1
                    val stems = buildStems(spec, mask, outFrames)
                    StemSeparator.Result(stems, System.currentTimeMillis() - started).also {
                        AnalysisLog.warn("roformer ${left.size} samples in ${it.millis}ms")
                    }
                }
            }
        }.onFailure { AnalysisLog.warn("RoFormer separation failed", it) }.getOrNull()
    }

    private fun stftChannel(samples: FloatArray, channel: Int, into: java.nio.FloatBuffer) {
        val half = N_FFT / 2
        val padded = FloatArray(CHUNK_SAMPLES + N_FFT)
        fun at(i: Int): Float = if (i < samples.size) samples[i] else 0f
        for (i in 0 until CHUNK_SAMPLES) padded[half + i] = at(i)
        for (i in 1..half) {
            padded[half - i] = at(i)
            padded[half + CHUNK_SAMPLES - 1 + i] = at(CHUNK_SAMPLES - 1 - i)
        }
        val re = FloatArray(N_FFT)
        val im = FloatArray(N_FFT)
        for (frame in 0 until FRAMES) {
            val base = frame * HOP
            for (n in 0 until N_FFT) {
                re[n] = padded[base + n] * HANN_WINDOW[n]
                im[n] = 0f
            }
            fft2048(re, im)
            for (bin in 0 until BINS) {
                val idx = ((bin * 2 + channel) * FRAMES + frame) * 2
                into.put(idx, re[bin])
                into.put(idx + 1, im[bin])
            }
        }
    }

    /**
     * Applies complex mask multiplication `vocal = spec * mask` (with DC bin zeroed),
     * computes vocal vs instrumental power shares, and maps from RoFormer's (1025 bins, hop 441)
     * grid onto [StemSeparator.Stems]'s (2049 bins, hop 1024) grid.
     */
    private fun buildStems(
        spec: java.nio.FloatBuffer,
        mask: java.nio.FloatBuffer,
        outFrames: Int,
    ): StemSeparator.Stems {
        val outBins = StemSeparator.BINS
        val values = ByteArray(StemSeparator.STEMS * CHANNELS * outBins * outFrames)
        val hopRatio = StemSeparator.HOP.toFloat() / HOP.toFloat()
        for (ch in 0 until CHANNELS) {
            for (outFrame in 0 until outFrames) {
                val rfFrame = (outFrame * hopRatio).roundToInt().coerceIn(0, FRAMES - 1)
                for (outBin in 0 until outBins) {
                    val rfBin = (outBin / 2).coerceAtMost(BINS - 1)
                    val vocalByte: Byte
                    val instPartByte: Byte
                    if (rfBin == 0) {
                        // DC bin zeroed per MSST reference
                        vocalByte = 0
                        instPartByte = 85
                    } else {
                        val idx = ((rfBin * 2 + ch) * FRAMES + rfFrame) * 2
                        val sr = spec.get(idx)
                        val si = spec.get(idx + 1)
                        val mr = mask.get(idx)
                        val mi = mask.get(idx + 1)
                        val vr = sr * mr - si * mi
                        val vi = sr * mi + si * mr
                        val ir = sr - vr
                        val ii = si - vi
                        val vp = vr * vr + vi * vi
                        val ip = ir * ir + ii * ii
                        val total = vp + ip
                        val vShare = if (total > 1e-12f) (vp / total).coerceIn(0f, 1f) else 0f
                        val iPart = (1f - vShare) / 3f
                        vocalByte = (vShare * 255f).roundToInt().coerceIn(0, 255).toByte()
                        instPartByte = (iPart * 255f).roundToInt().coerceIn(0, 255).toByte()
                    }
                    val baseOffset = (ch * outBins + outBin) * outFrames + outFrame
                    val stemStride = CHANNELS * outBins * outFrames
                    values[StemSeparator.DRUMS * stemStride + baseOffset] = instPartByte
                    values[StemSeparator.BASS * stemStride + baseOffset] = instPartByte
                    values[StemSeparator.OTHER * stemStride + baseOffset] = instPartByte
                    values[StemSeparator.VOCALS * stemStride + baseOffset] = vocalByte
                }
            }
        }
        return StemSeparator.Stems(values, outFrames)
    }

    companion object {
        const val RATE = 44_100.0
        const val N_FFT = 2048
        const val HOP = 441
        const val BINS = N_FFT / 2 + 1 // 1025
        const val CHANNELS = 2
        const val FREQ_CH = BINS * CHANNELS // 2050
        const val CHUNK_SAMPLES = 352_800 // 8.00 s at 44.1 kHz
        const val CHUNK_SECONDS = CHUNK_SAMPLES / RATE
        const val FRAMES = CHUNK_SAMPLES / HOP + 1 // 801

        private val HANN_WINDOW = FloatArray(N_FFT) { n ->
            (0.5 * (1.0 - cos(2.0 * PI * n / N_FFT))).toFloat()
        }

        private val BIT_REV = IntArray(N_FFT) { i ->
            var x = i
            var r = 0
            repeat(11) { // log2(2048) = 11
                r = (r shl 1) or (x and 1)
                x = x ushr 1
            }
            r
        }

        private val COS_TABLE = FloatArray(N_FFT / 2) { k -> cos(-2.0 * PI * k / N_FFT).toFloat() }
        private val SIN_TABLE = FloatArray(N_FFT / 2) { k -> sin(-2.0 * PI * k / N_FFT).toFloat() }

        /** In-place iterative radix-2 forward FFT for N = 2048 (zero allocations). */
        private fun fft2048(re: FloatArray, im: FloatArray) {
            for (i in 0 until N_FFT) {
                val j = BIT_REV[i]
                if (j > i) {
                    val tr = re[i]; re[i] = re[j]; re[j] = tr
                    val ti = im[i]; im[i] = im[j]; im[j] = ti
                }
            }
            var size = 2
            while (size <= N_FFT) {
                val half = size ushr 1
                val step = N_FFT / size
                var i = 0
                while (i < N_FFT) {
                    var k = 0
                    for (j in 0 until half) {
                        val wr = COS_TABLE[k]
                        val wi = SIN_TABLE[k]
                        val uIdx = i + j
                        val vIdx = uIdx + half
                        val vr = re[vIdx]
                        val vi = im[vIdx]
                        val tr = vr * wr - vi * wi
                        val ti = vr * wi + vi * wr
                        re[vIdx] = re[uIdx] - tr
                        im[vIdx] = im[uIdx] - ti
                        re[uIdx] += tr
                        im[uIdx] += ti
                        k += step
                    }
                    i += size
                }
                size = size shl 1
            }
        }
    }
}
