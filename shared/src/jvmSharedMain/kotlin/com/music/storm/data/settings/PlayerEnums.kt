package com.music.storm.data.settings

/**
 * Stream bitrate ceiling on the YouTube fallback path — MEDIUM, HIGH and
 * LOSSLESS all mean "whatever the best available Opus format is" there; what
 * actually tells them apart is which other sources are allowed to answer
 * *before* YouTube gets asked. That part is [permits], and the rungs read:
 *
 * - [LOSSLESS] — the user's own addons and JioSaavn both asked.
 * - [HIGH] — the addons skipped, JioSaavn asked.
 * - [MEDIUM] and [LOW] — both skipped; YouTube's own Opus ladder is all there
 *   is, capped at [maxKbps].
 *
 * [hourly] is what the ceiling costs in data over an hour of listening, which
 * is the only part of this a user actually cares about on a metered plan.
 */
enum class AudioQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val hourly: String,
) {
    LOW(64, "Low", "~64 kbps · smallest download", "29 MB/hr"),
    MEDIUM(Int.MAX_VALUE, "Medium", "Best available · ~171 kbps Opus", "77 MB/hr"),
    HIGH(Int.MAX_VALUE, "High", "JioSaavn up to 320kbps, YouTube fallback", "144 MB/hr"),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Your addons + JioSaavn, bit-exact where available", "300+ MB/hr"),
    ;
}

/** What the phone's main player uses. */
enum class PlayerTheme {
    /** Standard Storm player with artwork-driven mesh backdrop. */
    DEFAULT,

    /** The cover blurred across the whole screen (Simple). */
    SIMPLE,

    /** Four quantised drifting colour blobs behind the whole screen (Legacy / Glassy). */
    LEGACY,

    /** Mochy-Music 1:1 Poster style: giant circular cover, curved rim visualizer & seek arc, expressive lyrics, vertical pills. */
    POSTER,

    /** Melzo 1:1 Spotify player: cover-tinted gradient, hairline seek bar, white play disc, green check, inline lyrics card. */
    MELZO,

    /** 1:1 Auren (Auden) player: seamless full-bleed continuation mesh, Auden liquid glass controls, and full live Studio editing. */
    AUREN,
}

/** Background treatment behind the Poster Style player. */
enum class PosterBackgroundStyle {
    COVER_GRADIENT,
    DARK_GRADIENT,
    PURE_BLACK,
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}
