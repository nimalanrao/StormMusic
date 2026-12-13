package com.music.storm.playback

import com.music.storm.data.settings.OutputPcmMode
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioDecoderPriorityTest {

    @Test
    fun defaultOrderPrefersInprocWhenPresent() {
        val entries = listOf(
            AudioDecoders.Entry("c2.android.flac.decoder", AudioDecoders.Kind.PLATFORM),
            AudioDecoders.Entry("c2.android.inproc.flac.decoder", AudioDecoders.Kind.INPROC),
            AudioDecoders.Entry("OMX.google.flac.decoder", AudioDecoders.Kind.GOOGLE),
        )
        val ordered = AudioDecoders.defaultOrder(AudioDecoders.Format.FLAC, entries)
        assertEquals(
            listOf(
                "c2.android.inproc.flac.decoder",
                "c2.android.flac.decoder",
                "OMX.google.flac.decoder",
            ),
            ordered.map { it.name },
        )
    }

    @Test
    fun defaultEnabledExcludesSamsungFlac() {
        val enabled = AudioDecoders.defaultEnabled(
            listOf(
                "c2.android.inproc.flac.decoder",
                "c2.android.flac.decoder",
                "c2.sec.flac.decoder",
                "OMX.SEC.FLAC.Decoder",
            ),
        )
        assertEquals(
            setOf("c2.android.inproc.flac.decoder", "c2.android.flac.decoder"),
            enabled,
        )
    }

    @Test
    fun applyPriorityRespectsOrderAndEnabledSet() {
        val candidates = listOf("c2.android.flac.decoder", "c2.android.inproc.flac.decoder", "OMX.google.flac.decoder")
        val result = AudioDecoders.applyPriority(
            candidates = candidates,
            order = listOf("OMX.google.flac.decoder", "c2.android.flac.decoder", "c2.android.inproc.flac.decoder"),
            enabled = setOf("OMX.google.flac.decoder", "c2.android.inproc.flac.decoder"),
            nameOf = { it },
        )
        assertEquals(listOf("OMX.google.flac.decoder", "c2.android.inproc.flac.decoder"), result)
    }

    @Test
    fun applyPriorityFallsBackToAllCandidatesWhenEnabledMatchesNothing() {
        val candidates = listOf("c2.android.flac.decoder", "OMX.google.flac.decoder")
        val result = AudioDecoders.applyPriority(
            candidates = candidates,
            order = listOf("nonexistent"),
            enabled = setOf("nonexistent"),
            nameOf = { it },
        )
        assertEquals(candidates, result)
    }

    @Test
    fun floatGuardFiltersSamsungOnlyOnFlacFloat32() {
        val candidates = listOf("c2.sec.flac.decoder", "c2.android.flac.decoder")
        assertEquals(
            listOf("c2.android.flac.decoder"),
            AudioDecoders.applyFloatGuard(AudioDecoders.Format.FLAC, candidates, OutputPcmMode.FLOAT_32) { it },
        )
        assertEquals(
            candidates,
            AudioDecoders.applyFloatGuard(AudioDecoders.Format.FLAC, candidates, OutputPcmMode.PCM_16) { it },
        )
    }
}
