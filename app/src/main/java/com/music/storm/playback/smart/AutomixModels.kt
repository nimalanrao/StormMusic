package com.music.storm.playback.smart

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.music.storm.data.Http
import com.music.storm.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest

/**
 * Automix's two ONNX models and Karaoke's stem separator, fetched once from a
 * GitHub release instead of riding in every APK.
 *
 * Automix's are 31 MB between them and Karaoke's 52 MB, and most installs never
 * turn either on, so shipping them would make every download and every update
 * far larger for features few use. Automix's are fetched the first time Automix
 * is switched on (or at launch, if it already is) into the same `filesDir` paths
 * the APK used to unpack them to — so anyone who had Automix running before keeps
 * their copies and downloads nothing. Karaoke's is fetched the first time Karaoke
 * is switched on, and only on a phone that may be able to run it
 * ([com.music.storm.playback.karaoke.KaraokeDevice]).
 *
 * Until its models are on disk a feature simply finds none: Automix falls back to
 * plain crossfades, exactly as it does for any other analysis failure, and
 * Karaoke says it is getting ready.
 */
object AutomixModels {

    class Model(
        val fileName: String,
        val bytes: Long,
        val sha256: String,
        val customUrl: String? = null,
    )

    /**
     * The weights come from the latest app release, attached as
     * `model_<file>` so they list below the APKs. Every release must attach
     * both files under those names, or Automix cannot download them until one
     * does (the update checker only picks up `.apk` assets, so they never
     * confuse it). A copy is only kept if it matches the size and SHA-256
     * below, so new weights need a new app version, not just new assets. On
     * disk they keep the plain names.
     */
    private val RELEASE_URLS = listOf(
        "https://github.com/TeamBitChord/BitChord/releases/latest/download/model_",
        "https://github.com/kushagrasinghx/BitChord/releases/latest/download/model_",
    )

    val BEAT = Model(
        BeatTracker.MODEL_ASSET,
        23_138_816,
        "7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd",
    )
    val VOCALS = Model(
        VocalTracker.MODEL_ASSET,
        9_054_206,
        "a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb",
    )
    /**
     * SCNet, as exported by demixr/scnet-executorch v0.1.2 (`scnet_cpu.onnx`), constant-folded
     * and with its LSTM weights in int8: half its time was the LSTMs, and in int8 a segment
     * runs ~30% faster on a phone with stems within ~25 dB of the float model's.
     */
    val STEMS = Model(
        "stems_scnet_q8.onnx",
        26_844_182,
        "2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5",
    )
    /**
     * Mel-Band RoFormer (KimberleyJensen, MIT) exported to ONNX via
     * `santiquiroz/port-bs-roformer-onnx` (`models-v1.0`). Ultra-detailed voice-only
     * vocal separation (10.98 dB SDR). Optional user download for ONNX Karaoke mode.
     */
    val ROFORMER = Model(
        fileName = "mel_band_roformer_kim_T801.onnx",
        bytes = 931_054_408L,
        sha256 = "1b8afd7780d8a234527748821dee6bc746d346f2088751c12fd48e8c873f625a",
        customUrl = "https://github.com/santiquiroz/port-bs-roformer-onnx/releases/download/models-v1.0/mel_band_roformer_kim_T801.onnx",
    )
    private val AUTOMIX = listOf(BEAT, VOCALS)
    private val KARAOKE = listOf(STEMS)
    private val ROFORMER_LIST = listOf(ROFORMER)
    private val EVERY = AUTOMIX + KARAOKE

    /** The models this phone has a use for: Karaoke's only once it is on in Settings, and only where it may run. */
    private fun wanted(): List<Model> =
        if (com.music.storm.data.settings.AppSettings.karaokeFeature.value &&
            com.music.storm.playback.karaoke.KaraokeDevice.mayRun
        ) EVERY else AUTOMIX

    /** The wanted models together, for the settings line that says what is being fetched. */
    val totalBytes: Long get() = wanted().sumOf { it.bytes }

    /** What a Download in settings would fetch now. */
    val missingBytes: Long get() = wanted().filterNot(::isPresent).sumOf { it.bytes }

    /** What the models on disk take up. */
    val presentBytes: Long get() = EVERY.filter(::isPresent).sumOf { it.bytes }

    sealed interface State {
        data object Ready : State
        /** Not on disk, and nothing fetching them: Automix is off, or has not asked yet. */
        data object Missing : State
        data class Downloading(val fraction: Float, val downloadedBytes: Long = 0L, val totalBytes: Long = 0L) : State
        data object Failed : State
    }

    /** Independent download state for Automix (Beat + Vocals) models. */
    private val _state = MutableStateFlow<State>(State.Missing)
    val state: StateFlow<State> = _state.asStateFlow()

    /** Independent download state for Karaoke SCNet 4-stem model (`stems_scnet_q8.onnx`). */
    private val _karaokeState = MutableStateFlow<State>(State.Missing)
    val karaokeState: StateFlow<State> = _karaokeState.asStateFlow()

    /** Independent download state for BS-RoFormer ONNX vocal model (`mel_band_roformer_kim_T801.onnx`). */
    private val _roformerState = MutableStateFlow<State>(State.Missing)
    val roformerState: StateFlow<State> = _roformerState.asStateFlow()

    private const val TAG = "AutomixModels"

    /** After a failed fetch, how long an analysis pass waits before trying again on its own. */
    private const val RETRY_AFTER_MS = 2 * 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    @Volatile private var filesDir: File? = null
    private var automixJob: Job? = null
    private var karaokeJob: Job? = null
    private var roformerJob: Job? = null
    private var automixFailedAt = 0L
    private var karaokeFailedAt = 0L
    private var roformerFailedAt = 0L

    /**
     * Called once at launch. Settles whether the models are already here and,
     * whenever Automix is (or becomes) on without them, starts fetching them.
     */
    fun install(context: Context) {
        synchronized(lock) {
            if (filesDir != null) return
            filesDir = context.applicationContext.filesDir
        }
        settleAll()
        scope.launch {
            AppSettings.smartFadeEnabled.collect { on ->
                // Switching Automix on is the user asking for it now, so a
                // recent failure does not hold this attempt back.
                if (on) requestAutomix(AUTOMIX, force = true)
            }
        }
    }

    /**
     * The path of [model] on disk, for a tracker about to open it.
     *
     * Throws [FileNotFoundException] while it is not there — the trackers treat
     * that like any unreadable model and produce nothing — and makes sure a
     * fetch is under way so a later pass finds it.
     */
    fun path(model: Model): String {
        val file = fileFor(model) ?: throw FileNotFoundException("AutomixModels.install was never called")
        if (isPresent(model)) return file.absolutePath
        when {
            model === ROFORMER -> requestRoformer(force = false)
            model in KARAOKE -> requestKaraoke(force = false)
            else -> requestAutomix(AUTOMIX, force = false)
        }
        throw FileNotFoundException("${model.fileName} has not been downloaded yet")
    }

    /** Settings' Download / Retry: fetch whatever is missing now, whether or not Automix is on. */
    fun download() = requestAutomix(AUTOMIX, force = true)

    /** Karaoke switched on: its model now, whatever a recent failure says. */
    fun downloadKaraoke() = requestKaraoke(force = true)

    /** Download the optional BS-RoFormer / Mel-Band RoFormer ONNX vocal model. */
    fun downloadRoformer() = requestRoformer(force = true)

    /** Delete the optional BS-RoFormer ONNX vocal model to free storage. */
    fun deleteRoformer() {
        synchronized(lock) {
            if (roformerJob?.isActive == true) return
            deleteFiles(ROFORMER_LIST)
            roformerFailedAt = 0L
            settleRoformer()
        }
    }

    /** True when the Karaoke stem separation model (`stems_scnet_q8.onnx`) is present on disk. */
    val isKaraokeModelReady: Boolean get() = isPresent(STEMS)

    /** True when the optional BS-RoFormer ONNX vocal model is present on disk. */
    val isRoformerModelReady: Boolean get() = isPresent(ROFORMER)

    /** Size in bytes of the Karaoke stem separation model. */
    val karaokeModelBytes: Long get() = STEMS.bytes

    /** Exact size in bytes of the BS-RoFormer ONNX vocal model (~931 MB). */
    val roformerModelBytes: Long get() = ROFORMER.bytes

    /**
     * Karaoke's model only, once this phone has turned out too slow for it: the space
     * goes back and nothing fetches it again. Left alone while a download is running.
     */
    fun deleteKaraoke() {
        synchronized(lock) {
            if (karaokeJob?.isActive == true) return
            deleteFiles(KARAOKE)
            karaokeFailedAt = 0L
            settleKaraoke()
        }
    }

    /**
     * Settings' Delete: removes every Automix + SCNet model (and any half-finished download)
     * to free the space. Refused while a download is running.
     */
    fun delete(): Boolean {
        synchronized(lock) {
            if (automixJob?.isActive == true || karaokeJob?.isActive == true) return false
            deleteFiles(EVERY)
            automixFailedAt = 0L
            karaokeFailedAt = 0L
            _state.value = State.Missing
            _karaokeState.value = State.Missing
        }
        Log.i(TAG, "Automix and Karaoke models deleted")
        return true
    }

    private fun deleteFiles(models: List<Model>) {
        for (model in models) {
            fileFor(model)?.let { file ->
                file.delete()
                File(file.parentFile, "${model.fileName}.part").delete()
            }
        }
    }

    private fun settleAll() {
        settleAutomix()
        settleKaraoke()
        settleRoformer()
    }

    private fun settleAutomix() {
        _state.value = if (AUTOMIX.all(::isPresent)) State.Ready else State.Missing
    }

    private fun settleKaraoke() {
        _karaokeState.value = if (KARAOKE.all(::isPresent)) State.Ready else State.Missing
    }

    private fun settleRoformer() {
        _roformerState.value = if (ROFORMER_LIST.all(::isPresent)) State.Ready else State.Missing
    }

    private fun fileFor(model: Model): File? = filesDir?.let { File(it, model.fileName) }

    /**
     * A file of exactly the published size is taken as the model. Every copy
     * this class writes is checked against its SHA-256 before it is renamed
     * into place.
     */
    private fun isPresent(model: Model): Boolean {
        val len = fileFor(model)?.length() ?: return false
        return if (model.sha256.isEmpty()) len > 10_000_000L else len == model.bytes
    }

    private fun requestAutomix(models: List<Model>, force: Boolean) {
        synchronized(lock) {
            if (filesDir == null || automixJob?.isActive == true) return
            if (models.all(::isPresent)) {
                settleAutomix()
                return
            }
            if (!force && automixFailedAt != 0L && SystemClock.elapsedRealtime() - automixFailedAt < RETRY_AFTER_MS) return
            automixJob = scope.launch {
                fetchGroup(
                    models = models,
                    targetState = _state,
                    onSuccess = {
                        synchronized(lock) { automixFailedAt = 0L }
                        settleAutomix()
                    },
                    onFailure = {
                        synchronized(lock) { automixFailedAt = SystemClock.elapsedRealtime() }
                        _state.value = State.Failed
                    },
                )
            }
        }
    }

    private fun requestKaraoke(force: Boolean) {
        synchronized(lock) {
            if (filesDir == null || karaokeJob?.isActive == true) return
            if (KARAOKE.all(::isPresent)) {
                settleKaraoke()
                return
            }
            if (!force && karaokeFailedAt != 0L && SystemClock.elapsedRealtime() - karaokeFailedAt < RETRY_AFTER_MS) return
            karaokeJob = scope.launch {
                fetchGroup(
                    models = KARAOKE,
                    targetState = _karaokeState,
                    onSuccess = {
                        synchronized(lock) { karaokeFailedAt = 0L }
                        settleKaraoke()
                    },
                    onFailure = {
                        synchronized(lock) { karaokeFailedAt = SystemClock.elapsedRealtime() }
                        _karaokeState.value = State.Failed
                    },
                )
            }
        }
    }

    private fun requestRoformer(force: Boolean) {
        synchronized(lock) {
            if (filesDir == null || roformerJob?.isActive == true) return
            if (ROFORMER_LIST.all(::isPresent)) {
                settleRoformer()
                return
            }
            if (!force && roformerFailedAt != 0L && SystemClock.elapsedRealtime() - roformerFailedAt < RETRY_AFTER_MS) return
            roformerJob = scope.launch {
                fetchGroup(
                    models = ROFORMER_LIST,
                    targetState = _roformerState,
                    onSuccess = {
                        synchronized(lock) { roformerFailedAt = 0L }
                        settleRoformer()
                    },
                    onFailure = {
                        synchronized(lock) { roformerFailedAt = SystemClock.elapsedRealtime() }
                        _roformerState.value = State.Failed
                    },
                )
            }
        }
    }

    private fun fetchGroup(
        models: List<Model>,
        targetState: MutableStateFlow<State>,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
    ) {
        val missing = models.filterNot(::isPresent)
        val total = missing.sumOf { it.bytes }.coerceAtLeast(1L)
        var done = 0L
        targetState.value = State.Downloading(0f, 0L, total)
        try {
            for (model in missing) {
                fetch(model) { read ->
                    val current = (done + read).coerceAtMost(total)
                    targetState.value = State.Downloading(
                        fraction = (current.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                        downloadedBytes = current,
                        totalBytes = total,
                    )
                }
                done += model.bytes
            }
            onSuccess()
            Log.i(TAG, "Models ready: ${missing.joinToString { it.fileName }}")
        } catch (e: Exception) {
            Log.w(TAG, "Model download failed", e)
            onFailure()
        }
    }

    private fun fetch(model: Model, progress: (Long) -> Unit) {
        val target = fileFor(model) ?: return
        val part = File(target.parentFile, "${model.fileName}.part")
        val urls = model.customUrl?.let(::listOf) ?: RELEASE_URLS.map { it + model.fileName }
        var lastError: IOException? = null
        for (url in urls) {
            try {
                fetchFromUrl(model, url, part, target, progress)
                return
            } catch (e: IOException) {
                lastError = e
                Log.w(TAG, "Model fetch failed from $url: ${e.message}")
                part.delete()
            }
        }
        throw lastError ?: IOException("No URL available for ${model.fileName}")
    }

    private fun fetchFromUrl(
        model: Model,
        url: String,
        part: File,
        target: File,
        progress: (Long) -> Unit,
    ) {
        val request = Request.Builder().url(url).build()
        Log.i(TAG, "Fetching $url")
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for ${model.fileName}")
            val body = response.body ?: throw IOException("Empty body for ${model.fileName}")
            val expectedBytes = body.contentLength().takeIf { it > 0L } ?: model.bytes
            val verifyHash = model.sha256.isNotEmpty()
            val digest = if (verifyHash) MessageDigest.getInstance("SHA-256") else null
            var read = 0L
            body.byteStream().use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastReport = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        digest?.update(buffer, 0, n)
                        read += n
                        if (verifyHash && read > model.bytes) throw IOException("${model.fileName} is larger than expected")
                        if (read - lastReport >= 256 * 1024) {
                            lastReport = read
                            progress(read.coerceAtMost(expectedBytes))
                        }
                    }
                }
            }
            if (verifyHash) {
                val hash = digest!!.digest().joinToString("") { "%02x".format(it) }
                if (read != model.bytes || hash != model.sha256) {
                    part.delete()
                    throw IOException("${model.fileName} failed verification ($read bytes, sha256 $hash)")
                }
            } else if (read < 10_000_000L) {
                part.delete()
                throw IOException("${model.fileName} download incomplete ($read bytes)")
            }
        }
        if (!part.renameTo(target)) {
            part.delete()
            throw IOException("Could not move ${model.fileName} into place")
        }
        progress(model.bytes)
    }
}
