package com.music.storm.ui.player.studio

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import com.music.storm.data.settings.PlayerTheme

/**
 * Lightweight in-memory snapshot cache of real rendered player frames per [PlayerTheme].
 * Captured once when the expanded player settles so Settings -> Appearance displays an
 * authentic, zero-lag screenshot of the real currently playing player instead of a mock.
 */
object PlayerSnapshotCache {
    data class Entry(
        val songId: String?,
        val bitmap: ImageBitmap,
    )

    private val snapshots = mutableStateMapOf<PlayerTheme, Entry>()

    fun put(theme: PlayerTheme, songId: String?, bitmap: ImageBitmap) {
        snapshots[theme] = Entry(songId = songId, bitmap = bitmap)
    }

    fun get(theme: PlayerTheme, songId: String?): ImageBitmap? {
        val entry = snapshots[theme] ?: return null
        // Prefer exact match, or keep last valid real capture for that theme until a fresh one arrives.
        return if (songId == null || entry.songId == songId) entry.bitmap else entry.bitmap
    }

    fun hasExact(theme: PlayerTheme, songId: String?): Boolean {
        val entry = snapshots[theme] ?: return false
        return entry.songId == songId
    }
}
