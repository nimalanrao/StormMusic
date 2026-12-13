package com.music.storm

import com.music.storm.playback.StreamContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamContainerTest {

    @Test
    fun `dash reopen changes virtual uri while preserving playback identity`() {
        val original = "storm://watch?v=iQnRCdtECl8&n=Wait&a=M83&d=344"

        val reopened = StreamContainer.markedForManifestReopen(
            original,
            "application/dash+xml",
        )

        assertNotEquals(original, reopened)
        assertEquals("$original&manifest_reopen=dash", reopened)
        assertTrue(StreamContainer.hasManifestReopenMarker(reopened))
    }

    @Test
    fun `hls source-track reopen preserves source parameters and fragment`() {
        val original = "storm://source?s=addon-1&t=track-2&n=Wait#part"

        assertEquals(
            "storm://source?s=addon-1&t=track-2&n=Wait&manifest_reopen=hls#part",
            StreamContainer.markedForManifestReopen(
                original,
                "application/x-mpegURL",
            ),
        )
    }

    @Test
    fun `reopen marker is only recognised in the query`() {
        assertFalse(StreamContainer.hasManifestReopenMarker("storm://watch?v=x#?manifest_reopen=dash"))
        assertFalse(StreamContainer.hasManifestReopenMarker("storm://watch?v=manifest_reopen=dash"))
        assertTrue(StreamContainer.hasManifestReopenMarker("storm://watch?manifest_reopen=hls&v=x"))
    }

    @Test
    fun `non-manifest mime does not force a source rebuild`() {
        val original = "storm://watch?v=iQnRCdtECl8"

        assertEquals(
            original,
            StreamContainer.markedForManifestReopen(original, "audio/flac"),
        )
    }

    @Test
    fun `extensionless DASH skips progressive header warmup and byte threshold`() {
        val url = "https://im-fa.manifest.tidal.com/1/manifests/signed"
        StreamContainer.declare(url, "dash")

        assertEquals(false, StreamContainer.needsProgressiveHeaderWarmup(url))
        assertEquals(true, StreamContainer.hasProvenAudioBytes(url, 8 * 1024, 1024 * 1024))
    }

    @Test
    fun `progressive streams still require the proven byte prefix`() {
        val url = "https://cdn.example.com/audio.flac"

        assertEquals(true, StreamContainer.needsProgressiveHeaderWarmup(url))
        assertEquals(false, StreamContainer.hasProvenAudioBytes(url, 64 * 1024, 1024 * 1024))
        assertEquals(true, StreamContainer.hasProvenAudioBytes(url, 1024 * 1024, 1024 * 1024))
    }
}
