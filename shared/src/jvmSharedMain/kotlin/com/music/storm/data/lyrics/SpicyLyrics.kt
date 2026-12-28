package com.music.storm.data.lyrics

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * Spicy Lyrics API provider (`https://api.spicylyrics.org/v1/lyrics/{TRACK_ID}`).
 *
 * Supports Syllable, Line, and Static responses per `https://developers.spicylyrics.org/docs`.
 * Uses a user-configured Bearer secret key (`AppSettings.spicyLyricsApiKey` -> [apiKey])
 * when provided; returns null quietly on 401/403/404 so other providers answer immediately.
 */
object SpicyLyrics {

    private const val BASE_URL = "https://api.spicylyrics.org/v1"

    /** Optional `sl_sk_...` Bearer token configured by the user in Settings. */
    @Volatile
    var apiKey: String = ""

    fun lyrics(
        title: String,
        artist: String,
        durationMs: Long,
        isrc: String? = null,
    ): List<LyricLine>? {
        val key = apiKey.trim()
        val headers = if (key.isNotEmpty()) mapOf("Authorization" to "Bearer $key") else emptyMap()
        val trackId = isrc?.trim()?.takeIf { it.isNotEmpty() }
            ?: searchTrackId(title, artist, durationMs, headers)
            ?: return null
        val url = "$BASE_URL/lyrics".toHttpUrl().newBuilder()
            .addPathSegment(trackId)
            .build()
            .toString()
        val body = lyricsGet(url, headers) ?: return null
        return parse(body)
    }

    private fun searchTrackId(
        title: String,
        artist: String,
        durationMs: Long,
        headers: Map<String, String>,
    ): String? {
        if (title.isBlank()) return null
        val query = listOf(title.trim(), artist.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        val url = "$BASE_URL/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .build()
            .toString()
        val body = lyricsGet(url, headers) ?: return null
        val root = runCatching { lyricsJson.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val bodyEl = root["Body"] ?: root["body"] ?: root["tracks"] ?: root["results"] ?: return null
        val items = when (bodyEl) {
            is JsonArray -> bodyEl
            is JsonObject -> (bodyEl["Items"] ?: bodyEl["items"] ?: bodyEl["Tracks"] ?: bodyEl["tracks"] ?: bodyEl["Results"] ?: bodyEl["results"]) as? JsonArray
            else -> null
        } ?: return null
        if (items.isEmpty()) return null
        val best = items.mapNotNull { it as? JsonObject }.minByOrNull { item ->
            val dur = item.doubleField("durationMs", "DurationMs", "duration_ms")
                ?: item.doubleField("duration", "Duration")?.times(1000.0)
            if (dur != null && durationMs > 0L) kotlin.math.abs(dur - durationMs) else 0.0
        } ?: return null
        val idsObj = (best["ids"] ?: best["Ids"]) as? JsonObject
        return best.strField("id", "Id", "trackId", "spotifyId")
            ?: idsObj?.strField("spotify", "isrc", "apple")
    }

    internal fun parse(rawJson: String): List<LyricLine>? {
        val root = runCatching { lyricsJson.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val body = (root["Body"] ?: root["body"] ?: root) as? JsonObject ?: return null
        val type = body.strField("Type", "type").orEmpty().lowercase()

        return when (type) {
            "syllable" -> parseSyllable(body)
            "line" -> parseLine(body)
            "static" -> parseStatic(body)
            else -> parseSyllable(body) ?: parseLine(body) ?: parseStatic(body)
        }
    }

    private fun parseSyllable(body: JsonObject): List<LyricLine>? {
        val content = (body["Content"] ?: body["content"]) as? JsonArray ?: return null
        val out = ArrayList<LyricLine>(content.size)
        for (itemEl in content) {
            val item = itemEl as? JsonObject ?: continue
            val opposite = item.boolField("OppositeAligned", "oppositeAligned") == true
            val alignment = if (opposite) LyricAlignment.End else LyricAlignment.Start

            val leadObj = (item["Lead"] ?: item["lead"]) as? JsonObject ?: item
            val leadSyllables = (leadObj["Syllables"] ?: leadObj["syllables"]) as? JsonArray
            val leadStartMs = leadObj.secToMs("StartTime", "startTime") ?: continue
            val leadEndMs = leadObj.secToMs("EndTime", "endTime")
            val leadWords = parseSyllableWords(leadSyllables, leadStartMs, leadEndMs)
            val leadText = leadObj.strField("Text", "text")?.trim()?.takeIf { it.isNotEmpty() }
                ?: leadWords.joinToString(" ") { it.text }.trim()
            if (leadText.isEmpty()) continue

            val bgArray = (item["Background"] ?: item["background"]) as? JsonArray
            val bgLine = bgArray?.firstOrNull()?.let { it as? JsonObject }?.let { bg ->
                val bgStart = bg.secToMs("StartTime", "startTime") ?: leadStartMs
                val bgEnd = bg.secToMs("EndTime", "endTime") ?: leadEndMs
                val bgWords = parseSyllableWords((bg["Syllables"] ?: bg["syllables"]) as? JsonArray, bgStart, bgEnd)
                val bgText = bg.strField("Text", "text")?.trim()?.takeIf { it.isNotEmpty() }
                    ?: bgWords.joinToString(" ") { it.text }.trim()
                if (bgText.isNotEmpty()) {
                    LyricLine(
                        timeMs = bgStart,
                        text = bgText,
                        words = bgWords,
                        sungUntilMs = bgEnd ?: bgWords.lastOrNull()?.endMs,
                        alignment = alignment,
                    )
                } else null
            }

            out.add(
                LyricLine(
                    timeMs = leadStartMs,
                    text = leadText,
                    words = leadWords,
                    sungUntilMs = leadEndMs ?: leadWords.lastOrNull()?.endMs,
                    background = bgLine,
                    alignment = alignment,
                ),
            )
        }
        return out.takeIf { it.isNotEmpty() }?.withInstrumentalGaps()
    }

    private fun parseSyllableWords(
        syllables: JsonArray?,
        lineStartMs: Long,
        lineEndMs: Long?,
    ): List<LyricWord> {
        if (syllables == null || syllables.isEmpty()) return emptyList()
        val runs = ArrayList<TimedRun>(syllables.size)
        for (i in 0 until syllables.size) {
            val s = syllables[i] as? JsonObject ?: continue
            val rawText = s.strField("Text", "text") ?: continue
            if (rawText.isEmpty()) continue
            val startMs = s.secToMs("StartTime", "startTime") ?: lineStartMs
            val nextStart = (syllables.getOrNull(i + 1) as? JsonObject)?.secToMs("StartTime", "startTime")
            val endMs = s.secToMs("EndTime", "endTime") ?: nextStart ?: lineEndMs ?: (startMs + 250L)
            val isPartOfWord = s.boolField("IsPartOfWord", "isPartOfWord") ?: false
            val spacedText = if (isPartOfWord) rawText else "$rawText "
            runs.add(TimedRun(startMs, maxOf(startMs, endMs), spacedText))
        }
        return if (runs.isEmpty()) emptyList() else wordsFromRuns(runs, spacingIsExplicit = true)
    }

    private fun parseLine(body: JsonObject): List<LyricLine>? {
        val content = (body["Content"] ?: body["content"]) as? JsonArray ?: return null
        val out = ArrayList<LyricLine>(content.size)
        for (itemEl in content) {
            val item = itemEl as? JsonObject ?: continue
            val startMs = item.secToMs("StartTime", "startTime") ?: continue
            val endMs = item.secToMs("EndTime", "endTime")
            val text = item.strField("Text", "text")?.trim().orEmpty()
            if (text.isEmpty()) continue
            val opposite = item.boolField("OppositeAligned", "oppositeAligned") == true
            out.add(
                LyricLine(
                    timeMs = startMs,
                    text = text,
                    sungUntilMs = endMs,
                    alignment = if (opposite) LyricAlignment.End else LyricAlignment.Start,
                ),
            )
        }
        return out.takeIf { it.isNotEmpty() }?.withInstrumentalGaps()
    }

    private fun parseStatic(body: JsonObject): List<LyricLine>? {
        val lines = (body["Lines"] ?: body["lines"] ?: body["Content"] ?: body["content"]) as? JsonArray ?: return null
        val out = lines.mapNotNull { el ->
            val text = when (el) {
                is JsonObject -> el.strField("Text", "text")
                else -> runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
            }?.trim().orEmpty()
            if (text.isEmpty()) null else LyricLine(timeMs = 0L, text = text)
        }
        return out.takeIf { it.isNotEmpty() }
    }

    private fun JsonObject.strField(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { k -> (this[k] as? JsonElement)?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() } }

    private fun JsonObject.boolField(vararg keys: String): Boolean? =
        keys.firstNotNullOfOrNull { k -> (this[k] as? JsonElement)?.let { runCatching { it.jsonPrimitive.booleanOrNull }.getOrNull() } }

    private fun JsonObject.doubleField(vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { k -> (this[k] as? JsonElement)?.let { runCatching { it.jsonPrimitive.doubleOrNull }.getOrNull() } }

    private fun JsonObject.secToMs(vararg keys: String): Long? =
        doubleField(*keys)?.let { (it * 1000.0).toLong().coerceAtLeast(0L) }
}
