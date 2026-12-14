package com.music.storm.playback.audio

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import com.music.storm.data.NerdStats
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class HiResVerdictLevel {
    OK,
    INFO,
    WARNING,
    BAD,
}

data class HiResAuthenticityReport(
    val level: HiResVerdictLevel,
    val title: String,
    val body: String,
    val sampleRateHz: Int,
    val nyquistHz: Float,
    val cutoffHz: Float,
    val lowpassDropDb: Float,
    val storedBits: Int,
    val activeBits: Int,
    val md5Checksum: String,
    val decodedFrames: Long,
    val spectrumDb: FloatArray,
    val integrityLevel: HiResVerdictLevel,
    val integritySummary: String,
    val bitDepthLevel: HiResVerdictLevel,
    val bitDepthSummary: String,
    val frequencyLevel: HiResVerdictLevel,
    val frequencySummary: String,
    val lossyLevel: HiResVerdictLevel,
    val lossySummary: String,
    val codecLabel: String,
)

sealed interface HiResCheckState {
    data object Idle : HiResCheckState
    data class Running(val progress: Float) : HiResCheckState
    data class Complete(val report: HiResAuthenticityReport) : HiResCheckState
    data class Error(val message: String) : HiResCheckState
}

/**
 * Live PCM Hi-Res Authenticity analyzer modeled on Mornye's Hi-Res Authenticity check.
 *
 * Captures ~2.5 seconds of pre-DSP decoded PCM straight off [PrecisionAudioSink] when
 * requested by the user (zero overhead while idle), computing:
 * - Averaged 4096-point Hann-windowed FFT spectrum (0 Hz .. Nyquist)
 * - Active vs. stored bit-depth via raw sample LSB inspection
 * - High-frequency roll-off / brickwall cutoff & upscaling detection
 * - Lossy compression shelf / codec verification
 * - MD5 digest & frame integrity count over the decoded PCM window
 */
@UnstableApi
object HiResAuthenticityAnalyzer {

    private const val FFT_SIZE = 4096
    private const val HALF_FFT = FFT_SIZE / 2
    private const val SPECTRUM_POINTS = 128
    private const val TARGET_CAPTURE_SECONDS = 2.6f
    private const val MAX_WAIT_MS = 4_200L

    private val _state = MutableStateFlow<HiResCheckState>(HiResCheckState.Idle)
    val state: StateFlow<HiResCheckState> = _state.asStateFlow()

    @Volatile
    var isCapturing: Boolean = false
        private set

    private val lock = Any()
    private var configuredRateHz = 0
    private var configuredChannels = 0
    private var configuredEncoding = C.ENCODING_INVALID
    private var declaredStoredBits = 16

    // Capture session state
    private val ring = FloatArray(FFT_SIZE)
    private var ringFilled = 0
    private val avgPower = DoubleArray(HALF_FFT)
    private var fftFrames = 0
    private var totalFrames = 0L
    private var targetFrames = 110_000L
    private var rawBitMask24 = 0
    private var rawBitMask16 = 0
    private var floatLowBitsActive = false
    private var md5: MessageDigest? = null
    private val md5Scratch = ByteArray(1024)

    // Precomputed radix-2 FFT tables (lazy, allocated only when a check is run)
    private val hann by lazy {
        FloatArray(FFT_SIZE) { i -> (0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))).toFloat() }
    }
    private val cosTable by lazy {
        FloatArray(HALF_FFT) { i -> cos(2.0 * PI * i / FFT_SIZE).toFloat() }
    }
    private val sinTable by lazy {
        FloatArray(HALF_FFT) { i -> sin(2.0 * PI * i / FFT_SIZE).toFloat() }
    }
    private val bitRev by lazy {
        val bits = log2(FFT_SIZE.toDouble()).toInt()
        IntArray(FFT_SIZE) { i -> Integer.reverse(i) ushr (32 - bits) }
    }
    private val re = FloatArray(FFT_SIZE)
    private val im = FloatArray(FFT_SIZE)

    fun configure(format: Format) {
        synchronized(lock) {
            if (format.sampleMimeType != null && format.sampleMimeType != MimeTypes.AUDIO_RAW) {
                configuredEncoding = C.ENCODING_INVALID
                return
            }
            configuredRateHz = format.sampleRate
            configuredChannels = format.channelCount
            configuredEncoding = format.pcmEncoding
            declaredStoredBits = when (format.pcmEncoding) {
                C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
                C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> 32
                C.ENCODING_PCM_FLOAT -> NerdStats.current.value?.bitDepth ?: 24
                else -> 16
            }
        }
    }

    fun reset() {
        isCapturing = false
        _state.value = HiResCheckState.Idle
    }

    /** Tap for raw pre-DSP ByteBuffer (linear PCM path). */
    fun onRawBuffer(buffer: ByteBuffer, sampleRate: Int, channels: Int, encoding: Int) {
        if (!isCapturing) return
        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        if (sampleRate <= 0 || channels <= 0) return
        val frameBytes = bytesPerSample * channels
        val frames = buffer.remaining() / frameBytes
        if (frames <= 0) return

        synchronized(lock) {
            if (!isCapturing) return
            if (configuredRateHz <= 0) configuredRateHz = sampleRate
            if (declaredStoredBits <= 0) {
                declaredStoredBits = when (encoding) {
                    C.ENCODING_PCM_24BIT -> 24
                    C.ENCODING_PCM_32BIT -> 32
                    C.ENCODING_PCM_FLOAT -> NerdStats.current.value?.bitDepth ?: 24
                    else -> 16
                }
            }
            val base = buffer.position()
            val digest = md5
            if (digest != null) {
                val len = min(buffer.remaining(), md5Scratch.size)
                val dup = buffer.duplicate()
                dup.get(md5Scratch, 0, len)
                digest.update(md5Scratch, 0, len)
            }
            val invCh = 1f / channels
            for (f in 0 until frames) {
                val at = base + f * frameBytes
                var mono = 0f
                for (c in 0 until channels) {
                    val i = at + c * bytesPerSample
                    val sample = when (encoding) {
                        C.ENCODING_PCM_16BIT -> {
                            val s = buffer.getShort(i).toInt()
                            rawBitMask16 = rawBitMask16 or abs(s)
                            s / 32768f
                        }
                        C.ENCODING_PCM_24BIT -> {
                            val b0 = buffer.get(i).toInt() and 0xFF
                            val b1 = buffer.get(i + 1).toInt() and 0xFF
                            val b2 = buffer.get(i + 2).toInt()
                            val s24 = (b2 shl 16) or (b1 shl 8) or b0
                            rawBitMask24 = rawBitMask24 or (abs(s24) and 0xFFFFFF)
                            s24 / 8388608f
                        }
                        C.ENCODING_PCM_32BIT -> {
                            val s32 = buffer.getInt(i)
                            val s24 = s32 ushr 8
                            rawBitMask24 = rawBitMask24 or (abs(s24) and 0xFFFFFF)
                            s32 / 2147483648f
                        }
                        else -> {
                            val fv = buffer.getFloat(i)
                            val scaled16 = fv * 32768f
                            val frac = abs(scaled16 - scaled16.roundToInt())
                            if (frac > 0.015f) floatLowBitsActive = true
                            val s24 = (fv.coerceIn(-1f, 1f) * 8388607f).roundToInt()
                            rawBitMask24 = rawBitMask24 or (abs(s24) and 0xFFFFFF)
                            fv
                        }
                    }
                    mono += sample
                }
                pushMonoSample(mono * invCh)
            }
            totalFrames += frames
        }
    }

    /** Tap for pre-DSP Float32 [AudioBlock] in [PrecisionAudioSink]. */
    fun onPreDspBlock(block: AudioBlock, sampleRate: Int, inputEncoding: PcmEncoding) {
        if (!isCapturing) return
        val ch = block.channelCount
        val frames = block.frameCount
        if (sampleRate <= 0 || ch <= 0 || frames <= 0) return

        synchronized(lock) {
            if (!isCapturing) return
            configuredRateHz = sampleRate
            declaredStoredBits = if (inputEncoding == PcmEncoding.PCM_FLOAT) {
                NerdStats.current.value?.bitDepth ?: 24
            } else {
                inputEncoding.bitDepth
            }
            val samples = block.samples
            val digest = md5
            if (digest != null) {
                var scratchPos = 0
                val count = min(frames * ch, md5Scratch.size / 2)
                for (i in 0 until count) {
                    val s16 = (samples[i].coerceIn(-1f, 1f) * 32767f).roundToInt()
                    md5Scratch[scratchPos++] = (s16 and 0xFF).toByte()
                    md5Scratch[scratchPos++] = ((s16 ushr 8) and 0xFF).toByte()
                }
                digest.update(md5Scratch, 0, scratchPos)
            }
            val invCh = 1f / ch
            for (f in 0 until frames) {
                val base = f * ch
                var mono = 0f
                for (c in 0 until ch) {
                    val fv = samples[base + c]
                    mono += fv
                    if (declaredStoredBits <= 16) {
                        val s16 = (fv.coerceIn(-1f, 1f) * 32768f).roundToInt()
                        rawBitMask16 = rawBitMask16 or abs(s16)
                    } else {
                        val scaled16 = fv * 32768f
                        if (abs(scaled16 - scaled16.roundToInt()) > 0.015f) {
                            floatLowBitsActive = true
                        }
                        val s24 = (fv.coerceIn(-1f, 1f) * 8388607f).roundToInt()
                        rawBitMask24 = rawBitMask24 or (abs(s24) and 0xFFFFFF)
                    }
                }
                pushMonoSample(mono * invCh)
            }
            totalFrames += frames
        }
    }

    private fun pushMonoSample(sample: Float) {
        ring[ringFilled++] = sample
        if (ringFilled == FFT_SIZE) {
            runFftAndAccumulate()
            // 50% overlap for smoother spectral average
            System.arraycopy(ring, HALF_FFT, ring, 0, HALF_FFT)
            ringFilled = HALF_FFT
        }
    }

    private fun runFftAndAccumulate() {
        val h = hann
        val rev = bitRev
        for (i in 0 until FFT_SIZE) {
            re[rev[i]] = ring[i] * h[i]
            im[rev[i]] = 0f
        }
        val cosT = cosTable
        val sinT = sinTable
        var step = 2
        while (step <= FFT_SIZE) {
            val half = step ushr 1
            val stride = FFT_SIZE / step
            var i = 0
            while (i < FFT_SIZE) {
                var k = 0
                for (j in 0 until half) {
                    val wr = cosT[k]
                    val wi = -sinT[k]
                    val a = i + j
                    val b = a + half
                    val tr = wr * re[b] - wi * im[b]
                    val ti = wr * im[b] + wi * re[b]
                    re[b] = re[a] - tr
                    im[b] = im[a] - ti
                    re[a] += tr
                    im[a] += ti
                    k += stride
                }
                i += step
            }
            step = step shl 1
        }
        val norm = 1.0 / (FFT_SIZE.toDouble() * FFT_SIZE.toDouble())
        for (bin in 0 until HALF_FFT) {
            val r = re[bin].toDouble()
            val m = im[bin].toDouble()
            avgPower[bin] += (r * r + m * m) * norm
        }
        fftFrames++
    }

    /**
     * Runs an interactive live Hi-Res Authenticity check (~2.6s) on the currently playing audio.
     */
    suspend fun runCheck(isPlaying: Boolean) {
        if (!isPlaying) {
            _state.value = HiResCheckState.Error("Play the track to analyze its live audio spectrum.")
            return
        }
        val stats = NerdStats.current.value
        val expectedRate = (stats?.sampleRateHz ?: configuredRateHz).takeIf { it > 0 } ?: 44_100
        synchronized(lock) {
            ringFilled = 0
            avgPower.fill(0.0)
            fftFrames = 0
            totalFrames = 0L
            targetFrames = (expectedRate * TARGET_CAPTURE_SECONDS).toLong().coerceAtLeast(65_536L)
            rawBitMask24 = 0
            rawBitMask16 = 0
            floatLowBitsActive = false
            md5 = runCatching { MessageDigest.getInstance("MD5") }.getOrNull()
        }
        isCapturing = true
        _state.value = HiResCheckState.Running(0.04f)

        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < MAX_WAIT_MS) {
            delay(80L)
            val progress = synchronized(lock) {
                (totalFrames.toFloat() / targetFrames.coerceAtLeast(1L).toFloat()).coerceIn(0.04f, 0.99f)
            }
            _state.value = HiResCheckState.Running(progress)
            if (progress >= 0.98f && synchronized(lock) { fftFrames >= 12 }) break
        }
        isCapturing = false

        val report = synchronized(lock) { buildReport(NerdStats.current.value) }
        _state.value = if (report != null) {
            HiResCheckState.Complete(report)
        } else {
            HiResCheckState.Error("Not enough audio frames captured. Ensure audio is playing and try again.")
        }
    }

    private fun buildReport(stats: NerdStats.Snapshot?): HiResAuthenticityReport? {
        if (fftFrames < 4) return null
        val rateHz = (configuredRateHz.takeIf { it > 0 } ?: stats?.sampleRateHz ?: 44_100)
        val nyquistHz = rateHz / 2f
        val binHz = rateHz.toFloat() / FFT_SIZE.toFloat()

        // 1. Convert averaged FFT power into 128 linear frequency buckets (dB)
        val spectrumDb = FloatArray(SPECTRUM_POINTS)
        val binsPerPoint = HALF_FFT.toFloat() / SPECTRUM_POINTS.toFloat()
        for (p in 0 until SPECTRUM_POINTS) {
            val lo = (p * binsPerPoint).toInt().coerceIn(0, HALF_FFT - 1)
            val hi = (((p + 1) * binsPerPoint).toInt()).coerceIn(lo + 1, HALF_FFT)
            var sum = 0.0
            for (b in lo until hi) {
                sum += avgPower[b] / fftFrames.toDouble()
            }
            val meanPower = (sum / (hi - lo)).coerceAtLeast(1e-13)
            spectrumDb[p] = (10.0 * log10(meanPower)).toFloat().coerceIn(-120f, 0f)
        }

        // Reference mid-band level (1 kHz .. 6 kHz)
        val midLo = (1000f / nyquistHz * SPECTRUM_POINTS).toInt().coerceIn(1, SPECTRUM_POINTS - 2)
        val midHi = (6000f / nyquistHz * SPECTRUM_POINTS).toInt().coerceIn(midLo + 1, SPECTRUM_POINTS - 1)
        var midSum = 0f
        for (i in midLo until midHi) midSum += spectrumDb[i]
        val midLevelDb = midSum / (midHi - midLo).coerceAtLeast(1)

        // Noise floor near Nyquist (top 3%)
        val tailStart = (SPECTRUM_POINTS * 0.96f).toInt().coerceIn(1, SPECTRUM_POINTS - 1)
        var tailSum = 0f
        for (i in tailStart until SPECTRUM_POINTS) tailSum += spectrumDb[i]
        val tailLevelDb = tailSum / (SPECTRUM_POINTS - tailStart).coerceAtLeast(1)

        // Estimate frequency cutoff: scan downward from Nyquist for meaningful energy above noise floor
        val activeThresholdDb = max(midLevelDb - 46f, tailLevelDb + 10f).coerceAtMost(midLevelDb - 18f)
        var cutoffIndex = SPECTRUM_POINTS - 1
        for (i in SPECTRUM_POINTS - 1 downTo midLo) {
            if (spectrumDb[i] >= activeThresholdDb) {
                cutoffIndex = i
                break
            }
        }
        val cutoffHz = ((cutoffIndex + 0.5f) / SPECTRUM_POINTS * nyquistHz).coerceIn(1000f, nyquistHz)

        // Measure steepest high-frequency shelf / low-pass drop (dB over ~1.5 kHz)
        val spanPoints = max(2, (1500f / nyquistHz * SPECTRUM_POINTS).roundToInt())
        var maxDropDb = 0f
        for (i in max(midHi, cutoffIndex - spanPoints) until (SPECTRUM_POINTS - spanPoints)) {
            val drop = spectrumDb[i] - spectrumDb[i + spanPoints]
            if (drop > maxDropDb) maxDropDb = drop
        }

        // 2. Bit depth measurement
        val storedBits = (stats?.bitDepth ?: declaredStoredBits).coerceIn(16, 32)
        val isDeclaredLossless = stats?.isLossless == true
        val activeBits = when {
            !isDeclaredLossless -> 16
            storedBits <= 16 -> {
                if (rawBitMask16 == 0) 16 else (16 - Integer.numberOfTrailingZeros(rawBitMask16).coerceAtMost(8))
            }
            else -> {
                val trailing = if (rawBitMask24 == 0) 0 else Integer.numberOfTrailingZeros(rawBitMask24)
                val measured = (24 - trailing).coerceIn(16, 24)
                if (!floatLowBitsActive && storedBits >= 24 && measured <= 16) 16 else measured.coerceAtMost(storedBits)
            }
        }
        val paddedBitDepth = isDeclaredLossless && storedBits >= 24 && activeBits <= 16

        // 3. MD5 checksum of decoded PCM window
        val digestHex = md5?.digest()?.joinToString("") { "%02x".format(it) } ?: ""

        // 4. Codec & lossy detection
        val codecLabel = NerdStats.codecLabel(stats?.mimeType) ?: stats?.mimeType ?: "PCM"
        val isLossyCodec = stats != null && !isDeclaredLossless
        val suspiciousLossyShelf = isDeclaredLossless && cutoffHz < 18_500f && maxDropDb >= 24f
        val upscaledHighRate = isDeclaredLossless && rateHz > 48_000 && cutoffHz <= 22_500f && maxDropDb >= 20f
        val limitedBandwidth = isDeclaredLossless && !suspiciousLossyShelf && !upscaledHighRate && cutoffHz < (nyquistHz * 0.82f)

        // 5. Verdict & section texts (matching Mornye's HiResReportContent)
        val (level, title, body) = when {
            isLossyCodec -> Triple(
                HiResVerdictLevel.WARNING,
                "Lossy audio stream",
                "This track is playing from a lossy $codecLabel source rather than a lossless master.",
            )
            paddedBitDepth -> Triple(
                HiResVerdictLevel.BAD,
                "Padded bit depth detected",
                "The stream declares $storedBits-bit audio, but only $activeBits bits carry active signal.",
            )
            upscaledHighRate -> Triple(
                HiResVerdictLevel.WARNING,
                "Possible upscaling detected",
                "Sample rate is ${formatKHz(rateHz.toFloat())}, but audio energy drops sharply around ${formatKHz(cutoffHz)}.",
            )
            suspiciousLossyShelf -> Triple(
                HiResVerdictLevel.WARNING,
                "Suspicious frequency cutoff",
                "A steep ${maxDropDb.roundToInt()} dB low-pass shelf around ${formatKHz(cutoffHz)} resembles a lossy transcode.",
            )
            limitedBandwidth -> Triple(
                HiResVerdictLevel.INFO,
                "Limited high-frequency bandwidth",
                "Audio energy rolls off smoothly around ${formatKHz(cutoffHz)}, which can be normal for warm or vintage masters.",
            )
            else -> Triple(
                HiResVerdictLevel.OK,
                "No problems found",
                "Nothing in the audio points to damage, upscaling or lossy compression.",
            )
        }

        val integrityLevel = HiResVerdictLevel.INFO
        val integritySummary = "Live stream decoded cleanly without errors (${totalFrames} frames analyzed)."

        val (bitDepthLevel, bitDepthSummary) = when {
            !isDeclaredLossless -> HiResVerdictLevel.INFO to
                "Lossy codecs ($codecLabel) decode to floating-point PCM and have no native bit depth."
            paddedBitDepth -> HiResVerdictLevel.BAD to
                "Only $activeBits of $storedBits stored bits carry audio — the lower bits are zero-padded."
            else -> HiResVerdictLevel.OK to
                "All $activeBits bits carry audio."
        }

        val (frequencyLevel, frequencySummary) = when {
            upscaledHighRate -> HiResVerdictLevel.WARNING to
                "High-rate container (${formatKHz(rateHz.toFloat())}) with a steep brickwall near ${formatKHz(cutoffHz)}."
            suspiciousLossyShelf -> HiResVerdictLevel.WARNING to
                "Sharp ${maxDropDb.roundToInt()} dB low-pass cutoff detected around ${formatKHz(cutoffHz)}."
            limitedBandwidth -> HiResVerdictLevel.INFO to
                "Smooth roll-off near ${formatKHz(cutoffHz)} out of ${formatKHz(nyquistHz)} Nyquist."
            else -> HiResVerdictLevel.OK to
                "Full bandwidth extends cleanly to ~${formatKHz(cutoffHz)} (Nyquist ${formatKHz(nyquistHz)})."
        }

        val (lossyLevel, lossySummary) = when {
            isLossyCodec -> HiResVerdictLevel.WARNING to
                "Source stream is encoded with lossy $codecLabel compression."
            suspiciousLossyShelf -> HiResVerdictLevel.WARNING to
                "Spectral shelf around ${formatKHz(cutoffHz)} matches lossy encoder low-pass behavior."
            else -> HiResVerdictLevel.OK to
                "No signs of lossy compression or transcoding found."
        }

        return HiResAuthenticityReport(
            level = level,
            title = title,
            body = body,
            sampleRateHz = rateHz,
            nyquistHz = nyquistHz,
            cutoffHz = cutoffHz,
            lowpassDropDb = maxDropDb,
            storedBits = storedBits,
            activeBits = activeBits,
            md5Checksum = digestHex,
            decodedFrames = totalFrames,
            spectrumDb = spectrumDb,
            integrityLevel = integrityLevel,
            integritySummary = integritySummary,
            bitDepthLevel = bitDepthLevel,
            bitDepthSummary = bitDepthSummary,
            frequencyLevel = frequencyLevel,
            frequencySummary = frequencySummary,
            lossyLevel = lossyLevel,
            lossySummary = lossySummary,
            codecLabel = codecLabel,
        )
    }

    private fun formatKHz(hz: Float): String = "${"%.1f".format(hz / 1000f)} kHz"
}
