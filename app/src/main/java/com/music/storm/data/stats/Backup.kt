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

    enum class MigrationSource(
        val label: String,
        val appTag: String,
        val packages: List<String>,
        val fileHint: String,
    ) {
        BITCHORD(
            label = "BitChord",
            appTag = BITCHORD_APP_TAG,
            packages = listOf("com.music.bitchord", "com.music.bitchord.dev"),
            fileHint = "bitchord-backup.json",
        ),
        RECHORD(
            label = "ReChord",
            appTag = RECHORD_APP_TAG,
            packages = listOf("com.music.rechord", "com.rechord.preview"),
            fileHint = "rechord-backup.json",
        ),
    }

    /** Detailed pre-import breakdown shown to the user before confirming migration. */
    data class Preview(
        val sourceApp: String,
        val detectedSource: MigrationSource?,
        val versionName: String,
        val exportedAt: String,
        val months: Int,
        val totalPlays: Int,
        val uniqueTracks: Int,
        val uniqueArtists: Int,
        val listeningMinutes: Long,
        val settingsCount: Int,
        val skippedSettingsCount: Int,
        val categories: List<String>,
        val hasSearchHistory: Boolean,
        val pinnedPlaylistsCount: Int,
    )

    /** Launches BitChord or ReChord if installed on this device; returns true when launched. */
    fun launchExternalApp(context: Context, source: MigrationSource): Boolean {
        val pm = context.packageManager
        for (pkg in source.packages) {
            val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
        return false
    }

    /** Checks whether any variant of [source] is installed on this device. */
    fun isExternalAppInstalled(context: Context, source: MigrationSource): Boolean {
        val pm = context.packageManager
        return source.packages.any { pm.getLaunchIntentForPackage(it) != null }
    }

    /**
     * Parses a backup file and builds an exact [Preview] of what will be imported
     * without touching any on-device settings or listening history.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun inspectFrom(
        context: Context,
        source: Uri,
        expected: MigrationSource? = null,
    ): Result<Preview> = withContext(Dispatchers.IO) {
        runCatching {
            val file = context.contentResolver.openInputStream(source)
                ?.use { decodeAndValidate(it, expected = expected) }
                ?: error("Couldn't open that file")
            buildPreview(file)
        }
    }

    /**
     * Dedicated migration entrypoint for BitChord or ReChord: validates the `.json` export,
     * normalizes preferences for Storm, and imports selected sections cleanly.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun importMigrationFrom(
        context: Context,
        source: Uri,
        expected: MigrationSource,
        includeListening: Boolean = true,
        includeSettings: Boolean = true,
        preserveOnboarding: Boolean = false,
    ): Result<Summary> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(source)
                ?.use {
                    readFrom(
                        input = it,
                        expectedSource = expected,
                        includeListening = includeListening,
                        includeSettings = includeSettings,
                        preserveOnboarding = preserveOnboarding,
                    )
                }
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
    ): Result<Summary> = importMigrationFrom(
        context = context,
        source = source,
        expected = MigrationSource.BITCHORD,
        preserveOnboarding = preserveOnboarding,
    )

    /** Dedicated ReChord migration entrypoint. */
    suspend fun importReChordFrom(
        context: Context,
        source: Uri,
        preserveOnboarding: Boolean = false,
    ): Result<Summary> = importMigrationFrom(
        context = context,
        source = source,
        expected = MigrationSource.RECHORD,
        preserveOnboarding = preserveOnboarding,
    )

    @OptIn(ExperimentalSerializationApi::class)
    private fun decodeAndValidate(
        input: InputStream,
        expected: MigrationSource? = null,
    ): BackupFile {
        val file = runCatching { json.decodeFromStream(BackupFile.serializer(), input) }
            .getOrElse {
                val label = expected?.label ?: "Storm, BitChord, or ReChord"
                error("That doesn't look like a $label backup (.json)")
            }
        val fromBitChord = file.app.equals(BITCHORD_APP_TAG, ignoreCase = true)
        val fromReChord = file.app.equals(RECHORD_APP_TAG, ignoreCase = true)
        val fromStorm = file.app.equals(APP_TAG, ignoreCase = true)
        when (expected) {
            MigrationSource.BITCHORD -> require(fromBitChord) {
                "Please select a backup exported from BitChord (bitchord-backup-*.json)"
            }
            MigrationSource.RECHORD -> require(fromReChord || fromBitChord) {
                "Please select a backup exported from ReChord (rechord-backup-*.json)"
            }
            null -> require(fromStorm || fromBitChord || fromReChord) {
                "That backup is from another app"
            }
        }
        require(file.version <= SCHEMA_VERSION) {
            val appName = when {
                fromReChord -> "ReChord"
                fromBitChord -> "BitChord"
                else -> "Storm"
            }
            "That backup was written by a newer version of $appName"
        }
        return file
    }

    private fun buildPreview(file: BackupFile): Preview {
        val fromBitChord = file.app.equals(BITCHORD_APP_TAG, ignoreCase = true)
        val fromReChord = file.app.equals(RECHORD_APP_TAG, ignoreCase = true)
        val detected = when {
            fromReChord -> MigrationSource.RECHORD
            fromBitChord -> MigrationSource.BITCHORD
            else -> null
        }
        val decodedPrefs = file.settings.mapValues { it.value.decoded() }
        val normalizedPrefs = if (detected != null) {
            formatExternalPrefsForStorm(decodedPrefs, source = detected, preserveOnboarding = true)
        } else {
            decodedPrefs
        }
        val skipped = decodedPrefs.keys.count { key -> key in DROPPED_EXTERNAL_KEYS }
        val totalPlays = file.listening.sumOf { bucket -> bucket.tracks.sumOf { it.plays } }
        val uniqueTracks = file.listening.flatMap { bucket -> bucket.tracks.map { it.id } }.toSet().size
        val uniqueArtists = file.listening.flatMap { bucket -> bucket.artists.map { it.name } }.toSet().size
        val listeningMinutes = file.listening.sumOf { bucket -> bucket.tracks.sumOf { it.ms } } / 60_000L
        val hasSearchHistory = normalizedPrefs.keys.any { it.contains("search", ignoreCase = true) }
        val pinnedCount = (normalizedPrefs["pinned_playlists"] as? Set<*>)?.size ?: 0
        val categories = categorizeSettings(normalizedPrefs.keys)
        val appName = when {
            fromReChord -> "ReChord"
            fromBitChord -> "BitChord"
            else -> "Storm"
        }
        return Preview(
            sourceApp = appName,
            detectedSource = detected,
            versionName = file.versionName,
            exportedAt = file.exportedAt,
            months = file.listening.size,
            totalPlays = totalPlays,
            uniqueTracks = uniqueTracks,
            uniqueArtists = uniqueArtists,
            listeningMinutes = listeningMinutes,
            settingsCount = normalizedPrefs.size,
            skippedSettingsCount = skipped,
            categories = categories,
            hasSearchHistory = hasSearchHistory,
            pinnedPlaylistsCount = pinnedCount,
        )
    }

    private fun categorizeSettings(keys: Set<String>): List<String> = buildList {
        if (keys.any { it.startsWith("audio_quality") || it.contains("crossfade") || it.contains("smart_fade") || it.contains("replay_gain") || it.contains("skip_silence") || it.contains("dolby") || it.contains("bit_perfect") || it.contains("bluetooth") }) {
            add("Playback & Audio Quality")
        }
        if (keys.any { it.startsWith("eq_") || it.contains("equalizer") || it.contains("spatial") }) {
            add("Equalizer & Spatial DSP")
        }
        if (keys.any { it.contains("karaoke") }) {
            add("Karaoke & Stems")
        }
        if (keys.any { it.contains("lyric") || it.contains("translation") }) {
            add("Lyrics & Translation")
        }
        if (keys.any { it.contains("theme") || it.contains("canvas") || it.contains("artwork") || it.contains("cover") || it.contains("font") || it.contains("blur") || it.contains("glass") || it.contains("player_") }) {
            add("Appearance & Player")
        }
        if (keys.any { it.contains("home_") || it.contains("hide_recents") || it.contains("hide_top_picks") || it.contains("hide_home") }) {
            add("Home & Speed Dial")
        }
        if (keys.any { it.contains("search") }) {
            add("Search History")
        }
        if (keys.any { it.contains("pinned_playlists") || it.contains("library_") || it.contains("local_music") || it.contains("download") }) {
            add("Library & Downloads")
        }
        if (keys.any { it.contains("lastfm") || it.contains("listenbrainz") || it.contains("resonance") || it.contains("discord") || it.contains("scrobble") }) {
            add("Scrobbling & Discord")
        }
        if (keys.any { it.contains("proxy_") }) {
            add("Network & Proxy")
        }
    }

    /**
     * Reads a backup from [input] and applies it, under the same all-or-nothing
     * rule as [importFrom]: everything is parsed and checked before anything on
     * this device is touched. [input] is left open: the caller owns it.
     *
     * Accepts Storm (`"storm"`), BitChord (`"bitchord"`), and ReChord (`"rechord"`) exports.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun readFrom(
        input: InputStream,
        requireBitChord: Boolean = false,
        expectedSource: MigrationSource? = if (requireBitChord) MigrationSource.BITCHORD else null,
        includeListening: Boolean = true,
        includeSettings: Boolean = true,
        preserveOnboarding: Boolean = false,
    ): Summary = withContext(Dispatchers.IO) {
        val file = decodeAndValidate(input, expected = expectedSource)
        val fromBitChord = file.app.equals(BITCHORD_APP_TAG, ignoreCase = true)
        val fromReChord = file.app.equals(RECHORD_APP_TAG, ignoreCase = true)
        val externalSource = when {
            fromReChord -> MigrationSource.RECHORD
            fromBitChord -> MigrationSource.BITCHORD
            else -> null
        }

        val decodedPrefs = file.settings.mapValues { it.value.decoded() }
        val normalizedPrefs = if (externalSource != null) {
            formatExternalPrefsForStorm(decodedPrefs, source = externalSource, preserveOnboarding = preserveOnboarding)
        } else if (preserveOnboarding) {
            decodedPrefs - KEY_ONBOARDING_COMPLETE
        } else {
            decodedPrefs
        }

        val importedMonths = if (includeListening) {
            ListeningStats.importAll(file.listening)
            file.listening.size
        } else {
            0
        }
        val importedSettings = if (includeSettings) {
            AppSettings.importPrefs(normalizedPrefs)
            SearchHistory.reload()
            normalizedPrefs.size
        } else {
            0
        }
        Summary(
            months = importedMonths,
            settings = importedSettings,
            from = file.versionName,
            at = file.exportedAt,
            migratedFromBitChord = fromBitChord,
            migratedFromReChord = fromReChord,
        )
    }

    /**
     * Converts a BitChord or ReChord preference map into clean Storm preferences:
     * - Strips incompatible app-only keys (updater flags, ReChord-specific hub toggles)
     * - Carries over audio quality, EQ, loudness, karaoke, lyrics, home layout, playback, search history, theme, etc.
     * - Preserves onboarding state when invoked mid-setup so the user finishes cleanly
     */
    private fun formatExternalPrefsForStorm(
        raw: Map<String, Any?>,
        source: MigrationSource,
        preserveOnboarding: Boolean,
    ): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>(raw.size)
        for ((key, value) in raw) {
            if (value == null) continue
            if (key in DROPPED_EXTERNAL_KEYS) continue
            if (preserveOnboarding && key == KEY_ONBOARDING_COMPLETE) continue
            // Map external PlayerTheme names safely onto Storm's PlayerTheme enum
            if (key == "player_theme" && value is String) {
                val mapped = when (value.uppercase()) {
                    "SIMPLE" -> "SIMPLE"
                    "LEGACY" -> "LEGACY"
                    "POSTER" -> "POSTER"
                    else -> "DEFAULT"
                }
                out[key] = mapped
                continue
            }
            out[key] = value
        }
        out.putIfAbsent("custom_audio_decoders_enabled", true)
        out.putIfAbsent("hide_status_bar_in_player", true)
        if (source == MigrationSource.BITCHORD || source == MigrationSource.RECHORD) {
            out.putIfAbsent("canvas_over_cellular", true)
        }
        return out
    }

    /** What an import turned out to contain, for the line shown afterwards. */
    data class Summary(
        val months: Int,
        val settings: Int,
        val from: String,
        val at: String,
        val migratedFromBitChord: Boolean = false,
        val migratedFromReChord: Boolean = false,
    )

    private const val APP_TAG = "storm"
    private const val BITCHORD_APP_TAG = "bitchord"
    private const val RECHORD_APP_TAG = "rechord"
    private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    private val DROPPED_EXTERNAL_KEYS = setOf(
        "liquid_glass_mode",
        "update_skipped_version",
        "last_update_check",
        // ReChord-only local hub keys not used by Storm
        "library_scroll_style",
        "local_music_layout",
        "local_hub_hidden_categories",
        "app_mode",
        "local_music_respect_nomedia",
        "discord_artwork_source",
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
