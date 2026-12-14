package com.music.storm.data.stats

import android.content.Context
import android.net.Uri
import com.music.storm.BuildConfig
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.SearchHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The whole of what this app knows about you, as one JSON file you own.
 *
 * Two errands, and they are the same errand: moving to a new phone, and being
 * able to see what is being kept. Everything Replay counts lives only on this
 * device, which is the point of it — and the flip side of that is that a factory
 * reset takes it with no way back, so there has to be a way out.
 *
 * ## What is in it
 *
 * Every preference except credentials (see [AppSettings.exportPrefs]), and every
 * month of listening. Not the audio cache, the downloads or the artwork: those
 * are megabytes that re-fetch themselves, and a backup that is mostly cache is
 * one nobody keeps.
 *
 * ## Typed values rather than a JSON object
 *
 * Preferences come off Android as `Map<String, Any?>` and go back the same way,
 * where the *type* decides which `put` is called. Written as plain JSON, `0.5`
 * comes back a Double and lands in a Float preference as a class-cast crash the
 * first time it is read — weeks later, in a settings screen, with nothing
 * pointing at the import. So each value carries its type and is parsed back into
 * exactly the type it left as, and anything unrecognised is skipped rather than
 * guessed at.
 */
object Backup {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    /** The same rules without the indentation, for copies no one reads by eye. */
    private val compactJson = Json(json) { prettyPrint = false }

    /** A suggested filename, dated so successive exports don't collide. */
    fun suggestedName(): String =
        "storm-backup-${DateTimeFormatter.ofPattern("yyyy-MM-dd").format(
            Instant.now().atZone(ZoneId.systemDefault()),
        )}.json"

    /**
     * Writes a backup to [target], a document the user picked.
     *
     * Through the content resolver rather than a [java.io.File] because the
     * destination is wherever they chose — Drive, a USB stick, a folder this app
     * has no path to and no permission for. The picker grants access to that one
     * document and nothing else, which is the correct amount.
     */
    suspend fun exportTo(context: Context, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(target, "wt")
                ?.use { writeTo(it, pretty = true) }
                ?: error("Couldn't open that file for writing")
        }
    }

    /**
     * Writes a backup into [out], returning how many months of listening it
     * held. [out] is left open: the caller owns it.
     *
     * Streamed rather than built as one String and then copied to bytes, which
     * held the whole file in memory twice over — fine at a few hundred KB, an
     * out-of-memory waiting to happen in a background worker once Replay has
     * years in it. [pretty] is for a file someone may open and read; the Drive
     * copy is compressed and never read by a person, so it goes without.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun writeTo(out: OutputStream, pretty: Boolean): Int = withContext(Dispatchers.IO) {
        val buckets = ListeningStats.exportAll()
        val file = BackupFile(
            versionName = BuildConfig.VERSION_NAME,
            exportedAt = Instant.now().toString(),
            settings = AppSettings.exportPrefs().mapNotNull { (key, value) ->
                PrefValue.of(value)?.let { key to it }
            }.toMap(),
            listening = buckets,
        )
        (if (pretty) json else compactJson).encodeToStream(BackupFile.serializer(), file, out)
        out.flush()
        buckets.size
    }

    /**
     * Reads [source] and replaces this device's settings and listening with it.
     *
     * Validated before anything is written: a file that isn't one of ours, or is
     * from a schema this build can't read, is refused whole. A half-applied
     * import is worse than a refused one — it leaves settings from two devices
     * mixed together with nothing to say which came from where.
     */
    suspend fun importFrom(
        context: Context,
        source: Uri,
        preserveOnboarding: Boolean = false,
    ): Result<Summary> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(source)
                ?.use { readFrom(it, preserveOnboarding = preserveOnboarding) }
                ?: error("Couldn't open that file")
        }
    }

    /**
     * Dedicated BitChord migration entrypoint: reads a BitChord export (`.json`),
     * validates it, automatically normalizes and maps BitChord preferences into
     * Storm's schema, and imports all listening history & search history.
     */
    suspend fun importBitChordFrom(
        context: Context,
        source: Uri,
        preserveOnboarding: Boolean = false,
    ): Result<Summary> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(source)
                ?.use { readFrom(it, requireBitChord = true, preserveOnboarding = preserveOnboarding) }
                ?: error("Couldn't open that file")
        }
    }

    /**
     * Reads a backup from [input] and applies it, under the same all-or-nothing
     * rule as [importFrom]: everything is parsed and checked before anything on
     * this device is touched. [input] is left open: the caller owns it.
     *
     * Accepts both Storm (`"storm"`) and BitChord (`"bitchord"`) exports; when a
     * BitChord export is detected, preferences are automatically formatted for Storm.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun readFrom(
        input: InputStream,
        requireBitChord: Boolean = false,
        preserveOnboarding: Boolean = false,
    ): Summary = withContext(Dispatchers.IO) {
        val file = runCatching { json.decodeFromStream(BackupFile.serializer(), input) }
            .getOrElse {
                error(
                    if (requireBitChord) {
                        "That doesn't look like a BitChord backup (.json)"
                    } else {
                        "That doesn't look like a Storm or BitChord backup"
                    },
                )
            }
        val fromBitChord = file.app.equals(BITCHORD_APP_TAG, ignoreCase = true)
        if (requireBitChord) {
            require(fromBitChord) {
                "Please select a backup exported from BitChord (bitchord-backup-*.json)"
            }
        } else {
            require(file.app == APP_TAG || fromBitChord) { "That backup is from another app" }
        }
        require(file.version <= SCHEMA_VERSION) {
            "That backup was written by a newer version of ${if (fromBitChord) "BitChord" else "Storm"}"
        }

        val decodedPrefs = file.settings.mapValues { it.value.decoded() }
        val normalizedPrefs = if (fromBitChord) {
            formatBitChordPrefsForStorm(decodedPrefs, preserveOnboarding = preserveOnboarding)
        } else if (preserveOnboarding) {
            decodedPrefs - KEY_ONBOARDING_COMPLETE
        } else {
            decodedPrefs
        }

        ListeningStats.importAll(file.listening)
        AppSettings.importPrefs(normalizedPrefs)
        // Shares AppSettings' preference file, so it has already been
        // overwritten by the line above — it just doesn't know yet.
        SearchHistory.reload()
        Summary(
            months = file.listening.size,
            settings = normalizedPrefs.size,
            from = file.versionName,
            at = file.exportedAt,
            migratedFromBitChord = fromBitChord,
        )
    }

    /**
     * Converts a BitChord preference map into clean Storm preferences:
     * - Strips BitChord-only keys (karaoke, incompatible glass/updater flags)
     * - Keeps Storm defaults for Storm-specific features (Rust decoders, Legacy Liquid Glass, Listen Together off)
     * - Preserves onboarding state when invoked mid-setup so the user finishes cleanly
     * - Carries over audio quality, EQ, loudness, lyrics, playback, search history, theme, etc.
     */
    private fun formatBitChordPrefsForStorm(
        raw: Map<String, Any?>,
        preserveOnboarding: Boolean,
    ): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>(raw.size)
        for ((key, value) in raw) {
            if (value == null) continue
            if (key in BITCHORD_DROPPED_KEYS) continue
            if (preserveOnboarding && key == KEY_ONBOARDING_COMPLETE) continue
            out[key] = value
        }
        // Keep Listen Together disabled in Storm while WIP, and preserve Storm's default glass mode
        out["show_listen_together_button"] = false
        out.putIfAbsent("liquid_glass", true)
        out.putIfAbsent("liquid_glass_mode", "LEGACY")
        out.putIfAbsent("custom_audio_decoders_enabled", true)
        out.putIfAbsent("canvas_over_cellular", true)
        return out
    }

    /** What an import turned out to contain, for the line shown afterwards. */
    data class Summary(
        val months: Int,
        val settings: Int,
        val from: String,
        val at: String,
        val migratedFromBitChord: Boolean = false,
    )

    private const val APP_TAG = "storm"
    private const val BITCHORD_APP_TAG = "bitchord"
    private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    private val BITCHORD_DROPPED_KEYS = setOf(
        "karaoke_feature",
        "karaoke_vocal_level",
        "show_listen_together_button",
        "liquid_glass_mode",
        "update_skipped_version",
        "last_update_check",
    )

    /**
     * Bump when the shape below stops being readable by an older build. A file
     * from a *newer* schema is refused rather than partially read; one from an
     * older schema is read as-is, since every field has a default.
     */
    private const val SCHEMA_VERSION = 1

    @Serializable
    data class BackupFile(
        val app: String = APP_TAG,
        val version: Int = SCHEMA_VERSION,
        /** Which build wrote it — for the reader, not for any logic here. */
        val versionName: String = "",
        val exportedAt: String = "",
        val settings: Map<String, PrefValue> = emptyMap(),
        val listening: List<StoredBucket> = emptyList(),
    )

    /** One preference, with the type it has to be restored as. */
    @Serializable
    data class PrefValue(
        val type: String,
        val value: String? = null,
        val values: List<String> = emptyList(),
    ) {
        fun decoded(): Any? = when (type) {
            BOOLEAN -> value?.toBooleanStrictOrNull()
            INT -> value?.toIntOrNull()
            LONG -> value?.toLongOrNull()
            FLOAT -> value?.toFloatOrNull()
            STRING -> value
            STRING_SET -> values.toSet()
            else -> null
        }

        companion object {
            /**
             * Numbers go out as strings on purpose. JSON has one number type and
             * every parser picks its own Kotlin type back off it, which is
             * exactly the ambiguity this whole class exists to remove.
             */
            fun of(value: Any?): PrefValue? = when (value) {
                is Boolean -> PrefValue(BOOLEAN, value.toString())
                is Int -> PrefValue(INT, value.toString())
                is Long -> PrefValue(LONG, value.toString())
                is Float -> PrefValue(FLOAT, value.toString())
                is String -> PrefValue(STRING, value)
                is Set<*> -> PrefValue(STRING_SET, values = value.filterIsInstance<String>())
                else -> null
            }

            private const val BOOLEAN = "bool"
            private const val INT = "int"
            private const val LONG = "long"
            private const val FLOAT = "float"
            private const val STRING = "string"
            private const val STRING_SET = "stringSet"
        }
    }
}
