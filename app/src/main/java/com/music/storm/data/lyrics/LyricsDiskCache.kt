package com.music.storm.data.lyrics

import androidx.compose.runtime.Immutable
import com.music.storm.data.lyrics.LyricsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

@Immutable
data class CachedLyricsSummary(
    val videoId: String,
    val title: String,
    val artist: String,
    val source: LyricsSource?,
    val sourceLabel: String,
    val synced: Boolean,
    val sizeBytes: Long,
    val savedAtMs: Long,
)

@Serializable
private data class CachedLyricsPayload(
    val videoId: String,
    val title: String,
    val artist: String,
    val sourceName: String,
    val synced: Boolean,
    val enhancedLrc: String = "",
    val plainLrc: String = "",
    val savedAtMs: Long = 0L,
)

/**
 * Persistent on-disk cache for fetched song lyrics (`cacheDir/lyrics_cache_v1`).
 *
 * Keeps both word-synced enhanced LRC (`toEnhancedLrc`) and standard LRC/plain text (`toLrc`)
 * so reopening a track restores synced/syllable lyrics instantaneously offline without hitting
 * network providers again. Exposes live [entries] and [totalBytes] for Settings -> Storage.
 */
object LyricsDiskCache {
    private const val DIR_NAME = "lyrics_cache_v1"
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    @Volatile
    private var rootDir: File? = null

    private val _entries = MutableStateFlow<List<CachedLyricsSummary>>(emptyList())
    val entries: StateFlow<List<CachedLyricsSummary>> = _entries.asStateFlow()

    private val _totalBytes = MutableStateFlow(0L)
    val totalBytes: StateFlow<Long> = _totalBytes.asStateFlow()

    fun init(cacheDir: File) {
        val dir = File(cacheDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        rootDir = dir
        refreshIndex()
    }

    fun get(videoId: String): LyricsRepository.Result? {
        if (videoId.isBlank()) return null
        val file = fileFor(videoId) ?: return null
        if (!file.isFile) return null
        val payload = runCatching {
            json.decodeFromString(CachedLyricsPayload.serializer(), file.readText())
        }.getOrNull() ?: return null
        val raw = payload.enhancedLrc.ifBlank { payload.plainLrc }
        if (raw.isBlank()) return null
        val lines = ProviderLyrics.parse(raw)?.withBackgroundVocals()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        val source = LyricsSource.entries.firstOrNull { it.name == payload.sourceName }
            ?: LyricsSource.LRCLIB
        return LyricsRepository.Result(source = source, lines = lines)
    }

    fun put(
        videoId: String,
        title: String,
        artist: String,
        result: LyricsRepository.Result,
    ) {
        if (videoId.isBlank() || result.lines.isEmpty()) return
        val file = fileFor(videoId) ?: return
        val enhanced = result.lines.toEnhancedLrc()
        val plain = result.lines.toLrc()
        if (enhanced.isBlank() && plain.isBlank()) return
        val synced = EmbeddedLyrics.isSynced(result.lines)
        val payload = CachedLyricsPayload(
            videoId = videoId,
            title = title.ifBlank { videoId },
            artist = artist,
            sourceName = result.source.name,
            synced = synced,
            enhancedLrc = enhanced,
            plainLrc = plain,
            savedAtMs = System.currentTimeMillis(),
        )
        synchronized(lock) {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(json.encodeToString(CachedLyricsPayload.serializer(), payload))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
        refreshIndex()
    }

    /** Readable multi-line text for the Storage -> Cached lyrics viewer. */
    fun readReadableText(videoId: String): String? {
        val file = fileFor(videoId) ?: return null
        if (!file.isFile) return null
        val payload = runCatching {
            json.decodeFromString(CachedLyricsPayload.serializer(), file.readText())
        }.getOrNull() ?: return null
        val raw = payload.plainLrc.ifBlank { payload.enhancedLrc }
        if (raw.isBlank()) return null
        val parsed = ProviderLyrics.parse(raw)
        if (!parsed.isNullOrEmpty()) {
            return parsed.joinToString("\n") { line ->
                val bg = line.background?.text?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                (line.text + bg).trim()
            }
        }
        return raw
    }

    fun delete(videoId: String) {
        val file = fileFor(videoId) ?: return
        synchronized(lock) {
            runCatching { file.delete() }
        }
        refreshIndex()
    }

    fun clearAll() {
        val dir = rootDir ?: return
        synchronized(lock) {
            runCatching {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
        refreshIndex()
    }

    fun refreshIndex() {
        val dir = rootDir ?: return
        val list = mutableListOf<CachedLyricsSummary>()
        var bytes = 0L
        synchronized(lock) {
            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
            for (file in files) {
                val len = file.length()
                val payload = runCatching {
                    json.decodeFromString(CachedLyricsPayload.serializer(), file.readText())
                }.getOrNull() ?: continue
                bytes += len
                val src = LyricsSource.entries.firstOrNull { it.name == payload.sourceName }
                list += CachedLyricsSummary(
                    videoId = payload.videoId,
                    title = payload.title,
                    artist = payload.artist,
                    source = src,
                    sourceLabel = src?.label ?: payload.sourceName,
                    synced = payload.synced,
                    sizeBytes = len,
                    savedAtMs = payload.savedAtMs,
                )
            }
        }
        list.sortByDescending { it.savedAtMs }
        _entries.value = list
        _totalBytes.value = bytes
    }

    private fun fileFor(videoId: String): File? {
        val dir = rootDir ?: return null
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(videoId.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
        return File(dir, "$digest.json")
    }
}
