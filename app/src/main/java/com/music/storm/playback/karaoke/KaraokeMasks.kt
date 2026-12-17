package com.music.storm.playback.karaoke

import android.content.Context
import android.media.MediaDataSource
import android.net.Uri
import android.util.Log
import com.music.storm.download.DownloadStore
import com.music.storm.download.Downloads
import com.music.storm.playback.AudioCache
import com.music.storm.playback.smart.AudioDecoder
import com.music.storm.playback.smart.AutomixModels
import com.music.storm.playback.smart.LocalAudioSource
import com.music.storm.playback.smart.MelSpectrogram
import com.music.storm.playback.karaoke.TrackMasks.Result
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * [TrackMasks] for the playing track and the next one, their stems worked out on one
 * background thread while Karaoke is on.
 *
 * Read from the very copy the player is reading: the cached rendition its URI resolves to,
 * or the local file. Automix may measure a lighter sibling rendition, but a mask is only any
 * use lined up sample for sample with the audio it is applied to, and another encode (let
 * alone another cut) is not that. Only bytes already on disk are read; a window the player
 * hasn't downloaded yet waits for it.
 */
class KaraokeMasks(context: Context) {
    data class Item(val id: String, val uri: Uri, val durationSeconds: Double)

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver
    private val separator = StemSeparator(
        modelPath = { AutomixModels.path(AutomixModels.STEMS) },
        threadsProvider = {
            if (com.music.storm.data.settings.AppSettings.karaokeMultiThreadEnabled.value) {
                com.music.storm.data.settings.AppSettings.karaokeThreads.value.coerceIn(1, 8)
            } else {
                1
            }
        },
        lowMemoryProvider = { com.music.storm.data.settings.AppSettings.karaokeLowMemoryMode.value },
    )
    private val roformer = RoformerSeparator(
        modelPath = { AutomixModels.path(AutomixModels.ROFORMER) },
        threadsProvider = {
            if (com.music.storm.data.settings.AppSettings.karaokeMultiThreadEnabled.value) {
                com.music.storm.data.settings.AppSettings.karaokeThreads.value.coerceIn(1, 8)
            } else {
                1
            }
        },
        lowMemoryProvider = { com.music.storm.data.settings.AppSettings.karaokeLowMemoryMode.value },
    )
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(
        SupervisorJob() +
            Dispatchers.IO.limitedParallelism(1) +
            CoroutineExceptionHandler { _, error ->
                Log.w(TAG, "Karaoke worker error", error)
            },
    )
    private var order: List<Pair<String, TrackMasks>> = emptyList()
    private var job: Job? = null

    /** True while the stem model is still downloading. */
    @Volatile var awaitingModel = false
        private set

    /** Masks for [current] and [next], current worked first; any other track's are let go. */
    @Synchronized
    fun follow(current: Item?, next: Item?): Pair<TrackMasks?, TrackMasks?> {
        val held = order.toMap()
        order = listOfNotNull(current, next).distinctBy { it.id }.map { item ->
            val existing = held[item.id]?.also { it.updateDuration(item.durationSeconds) }
            item.id to (existing ?: TrackMasks(
                durationSeconds = item.durationSeconds,
                aheadWindows = { com.music.storm.data.settings.AppSettings.karaokeAheadWindows.value },
            ) { index -> window(item, index) })
        }
        if (job?.isActive != true) job = scope.launch {
            while (isActive) {
                val tracks = synchronized(this@KaraokeMasks) { order.map { it.second } }
                if (tracks.isEmpty()) break
                if (tracks.none { it.step() }) delay(IDLE_MS)
            }
        }
        val byId = order.toMap()
        return current?.let { byId[it.id] } to next?.let { byId[it.id] }
    }

    /** Clears cached per-track windows (e.g. when switching between Storm SCNet and ONNX RoFormer). */
    @Synchronized
    fun resetTracks() {
        order = emptyList()
    }

    /** Karaoke is off: stop working and let every mask go, and the model with its memory. */
    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
        order = emptyList()
        awaitingModel = false
        // On the same single thread, so after any segment still running.
        scope.launch {
            separator.close()
            roformer.close()
        }
    }

    private fun window(item: Item, index: Int): Result = try {
        // Apply user-configured CPU priority so Karaoke never starves the UI/audio threads.
        val priority = when (com.music.storm.data.settings.AppSettings.karaokeCpuPriority.value) {
            2 -> android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE
            1 -> android.os.Process.THREAD_PRIORITY_DEFAULT
            else -> android.os.Process.THREAD_PRIORITY_BACKGROUND
        }
        runCatching { android.os.Process.setThreadPriority(priority) }
        val start = index * TrackMasks.STEP_SECONDS
        if (item.durationSeconds > 0 && start >= item.durationSeconds) return Result.PastEnd
        val wantsRoformer = com.music.storm.data.settings.AppSettings.karaokeEngineMode.value == 1
        if (wantsRoformer) {
            if (!AutomixModels.isRoformerModelReady) {
                awaitingModel = true
                AutomixModels.downloadRoformer()
                return Result.NotYet
            }
        } else if (runCatching { AutomixModels.path(AutomixModels.STEMS) }.isFailure) {
            // path() has already asked for the download; this makes sure a recent failure doesn't hold it back.
            awaitingModel = true
            AutomixModels.downloadKaraoke()
            return Result.NotYet
        }
        awaitingModel = false
        val copy = copyOf(item.uri, item.id) ?: return Result.NotYet
        val began = System.currentTimeMillis()
        val end = start + WINDOW_SECONDS
        val decoded = copy.open()?.use { AudioDecoder.decodeRegionStereo(it, start, end) }
            // A whole copy that won't decode here: past its end, unless it's the first window.
            ?: return if (!copy.complete) Result.NotYet else if (index > 0) Result.PastEnd else Result.Failed
        val (pcm, realStart) = decoded
        val decodedAt = System.currentTimeMillis() // TEMP-TIMING
        val left = resampleOrFallback(pcm.left, pcm.sampleRate, TrackMasks.MODEL_RATE) ?: return Result.Failed
        val right = resampleOrFallback(pcm.right, pcm.sampleRate, TrackMasks.MODEL_RATE) ?: return Result.Failed
        val prepMillis = System.currentTimeMillis() - began
        Log.i(TAG, "TEMP-TIMING decode ${decodedAt - began} ms, resample ${System.currentTimeMillis() - decodedAt} ms at ${pcm.sampleRate}")
        val wanted = ((minOf(end, item.durationSeconds.takeIf { it > 0 } ?: end) - realStart) *
            TrackMasks.MODEL_RATE).toInt()
        // Short of what was asked for with more still to download: the rest isn't on disk yet.
        if (!copy.complete && left.size < wanted * 0.98) return Result.NotYet
        val samples = minOf(left.size, StemSeparator.SEGMENT_SAMPLES)
        if (samples == 0) return if (index > 0) Result.PastEnd else Result.Failed
        val result = if (wantsRoformer) {
            separator.close()
            roformer.separate(left.copyOf(samples), right.copyOf(samples))
                ?: if (AutomixModels.isKaraokeModelReady) {
                    // Graceful fallback to Storm 4-stem SCNet if RoFormer hits memory limits
                    roformer.close()
                    separator.separate(left.copyOf(samples), right.copyOf(samples))
                } else {
                    null
                }
        } else {
            roformer.close()
            separator.separate(left.copyOf(samples), right.copyOf(samples))
        } ?: return Result.Failed.also { Log.w(TAG, "No stems for ${item.id} window $index") }
        // Only benchmark steady-state SCNet windows (never penalize first-time cold ONNX
        // session creation, and never delete the user's model for heavy ONNX RoFormer).
        if (!wantsRoformer &&
            !result.coldOpen &&
            samples >= StemSeparator.SEGMENT_SAMPLES * 0.9 &&
            KaraokeDevice.record(TrackMasks.STEP_SECONDS, prepMillis + result.millis) ==
            KaraokeDevice.Verdict.TooSlow
        ) {
            AutomixModels.deleteKaraoke()
            return Result.Failed
        }
        Result.Ready(TrackMasks.Window(realStart, result.stems))
    } catch (e: Throwable) {
        Log.w(TAG, "Karaoke window $index failed for ${item.id}", e)
        Result.Failed
    }

    private fun resampleOrFallback(samples: FloatArray, inputRate: Double, outputRate: Double): FloatArray? {
        if (samples.isEmpty() || inputRate <= 0.0 || outputRate <= 0.0) return null
        if (kotlin.math.abs(inputRate - outputRate) < 1.0) return samples
        MelSpectrogram.resample(samples, inputRate, outputRate)?.let { return it }
        // Pure-Kotlin linear resampler fallback if native libstorm_analysis is unavailable.
        val ratio = inputRate / outputRate
        val outLen = (samples.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val last = samples.size - 1
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt()
            if (idx >= last) {
                out[i] = samples[last]
            } else {
                val frac = (pos - idx).toFloat()
                out[i] = samples[idx] + (samples[idx + 1] - samples[idx]) * frac
            }
        }
        return out
    }

    private class Copy(val complete: Boolean, val open: () -> MediaDataSource?)

    private fun copyOf(uri: Uri, mediaId: String): Copy? {
        if (LocalAudioSource.isLocal(uri)) return Copy(complete = true) { LocalAudioSource.open(resolver, uri) }
        val key = AudioCache.cacheKeyOf(uri)
        val exact = AudioCache.renditionForKey(key)
            ?: AudioCache.renditionsOf(uri).firstOrNull { it.key == key }
        if (exact != null) {
            return Copy(exact.isComplete) { AudioCache.renditionDataSource(uri, exact) }
        }
        // Downloaded tracks played via storm://watch?v=... may reside in Downloads rather than AudioCache.
        val videoId = uri.getQueryParameter("v") ?: mediaId
        val saved = Downloads.saved.value[videoId]
        if (saved != null && !saved.endsWith("/playlist.m3u8")) {
            val savedUri = runCatching { Uri.parse(saved) }.getOrNull()
            if (savedUri != null && LocalAudioSource.isLocal(savedUri) && DownloadStore.exists(appContext, savedUri)) {
                return Copy(complete = true) { LocalAudioSource.open(resolver, savedUri) }
            }
        }
        // Fall back to any cached rendition of the same track (e.g., #alt / #alt-noatmos / #hifi).
        val sibling = AudioCache.renditionsOf(uri)
            .sortedWith(compareByDescending<AudioCache.Rendition> { it.isComplete }.thenByDescending { it.cachedPrefix })
            .firstOrNull()
            ?: return null
        return Copy(sibling.isComplete) { AudioCache.renditionDataSource(uri, sibling) }
    }

    companion object {
        private const val TAG = "KaraokeMasks"
        private const val IDLE_MS = 250L
        private const val WINDOW_SECONDS = StemSeparator.SEGMENT_SECONDS
    }
}
