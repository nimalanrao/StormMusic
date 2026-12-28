package com.music.storm.data.lyrics

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * LastWave Lyrics API provider (`https://clashgram.org/v1/lyrics`, Clash-Projects/LastWaveLyricsAPI).
 *
 * Free, open-source line-synced and word-synced lyrics catalog supporting lookup by
 * ISRC, YouTube video ID, or title + artist + album + duration.
 */
object LastWaveLyrics {

    private const val ENDPOINT = "https://clashgram.org/v1/lyrics"

    @Serializable
    private data class Response(
        val syncType: String = "line",
        val lines: List<Line> = emptyList(),
    )

    @Serializable
    private data class Line(
        val start: Long = 0L,
        val end: Long? = null,
        val text: String = "",
        val isBg: Boolean = false,
        val vocalist: String? = null,
        val words: List<Word>? = null,
    )

    @Serializable
    private data class Word(
        val text: String = "",
        val start: Long = 0L,
        val end: Long? = null,
    )

    fun lyrics(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
        isrc: String? = null,
    ): List<LyricLine>? {
        val url = buildUrl(videoId, title, artist, durationMs, album, isrc) ?: return null
        val body = lyricsGet(url) ?: return null
        return parse(body)
    }

    internal fun buildUrl(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
        isrc: String?,
    ): String? {
        val hasId = !isrc.isNullOrBlank() || videoId.isNotBlank()
        val hasMeta = title.isNotBlank() && artist.isNotBlank()
        if (!hasId && !hasMeta) return null
        val builder = ENDPOINT.toHttpUrl().newBuilder()
        if (!isrc.isNullOrBlank()) builder.addQueryParameter("isrc", isrc.trim())
        if (videoId.isNotBlank()) builder.addQueryParameter("yt_id", videoId.trim())
        if (title.isNotBlank()) builder.addQueryParameter("title", title.trim())
        if (artist.isNotBlank()) builder.addQueryParameter("artist", artist.trim())
        if (!album.isNullOrBlank()) builder.addQueryParameter("album", album.trim())
        if (durationMs > 0L) builder.addQueryParameter("duration_ms", durationMs.toString())
        return builder.build().toString()
    }

    internal fun parse(body: String): List<LyricLine>? {
        val response = runCatching { lyricsJson.decodeFromString<Response>(body) }.getOrNull() ?: return null
        if (response.lines.isEmpty()) return null

        val nonEmpty = response.lines.filter { it.text.isNotBlank() || !it.words.isNullOrEmpty() }
        if (nonEmpty.isEmpty()) return null

        val singers = nonEmpty.map { it.vocalist?.takeIf { v -> v.isNotBlank() } }
        val alignments = lineAlignments(singers, emptyMap())

        val result = ArrayList<LyricLine>(nonEmpty.size)
        nonEmpty.forEachIndexed { idx, raw ->
            val nextStart = nonEmpty.getOrNull(idx + 1)?.start
            val lineEnd = raw.end ?: nextStart?.takeIf { it > raw.start }
            val words = buildWords(raw.words, lineEnd)
            val text = raw.text.trim().ifEmpty { words.joinToString(" ") { it.text } }
            if (text.isBlank()) return@forEachIndexed

            val line = LyricLine(
                timeMs = raw.start,
                text = text,
                words = words,
                sungUntilMs = lineEnd ?: words.lastOrNull()?.endMs,
                alignment = alignments.getOrElse(idx) { LyricAlignment.Start },
            )
            if (raw.isBg && result.isNotEmpty() && result.last().background == null) {
                val prev = result.removeAt(result.lastIndex)
                result.add(prev.copy(background = line))
            } else {
                result.add(line)
            }
        }
        if (result.isEmpty()) return null
        return result.withInstrumentalGaps()
    }

    private fun buildWords(rawWords: List<Word>?, lineEndMs: Long?): List<LyricWord> {
        if (rawWords.isNullOrEmpty()) return emptyList()
        val runs = rawWords.mapIndexedNotNull { idx, w ->
            if (w.text.isEmpty()) return@mapIndexedNotNull null
            val nextStart = rawWords.getOrNull(idx + 1)?.start
            val endMs = w.end ?: nextStart?.takeIf { it >= w.start } ?: lineEndMs?.takeIf { it >= w.start } ?: (w.start + 300L)
            TimedRun(w.start, maxOf(w.start, endMs), w.text)
        }
        return if (runs.isEmpty()) emptyList() else wordsFromRuns(runs)
    }
}
