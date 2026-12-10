package com.music.storm

import android.media.AudioDeviceInfo
import com.music.storm.data.settings.AudioQuality
import com.music.storm.data.sources.SourceConfig
import com.music.storm.data.sources.SourceKind
import com.music.storm.data.sources.SourceRegistry
import com.music.storm.data.sources.addon.AddonManifest
import com.music.storm.data.sources.addon.AddonQualityOption
import com.music.storm.playback.audio.LosslessOutput
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The two manifest switches an addon can set — `allowDownloads` and
 * `checkValidLossless` — and the output test the second one is gated on.
 */
class AddonPolicyTest {

    // Configured like the client's own, which is the one that reads manifests.
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun manifest(extra: String) =
        json.decodeFromString(AddonManifest.serializer(), """{"id":"x","name":"X","resources":["search","stream"]$extra}""")

    @Test
    fun `missing keys default to downloads allowed and no output check`() {
        val m = manifest("")
        assertTrue(m.downloadsAllowed)
        assertFalse(m.requiresLosslessOutput)
    }

    @Test
    fun `numbers booleans and strings are all read`() {
        for (off in listOf("0", "false", "\"0\"", "\"false\"")) {
            assertFalse(off, manifest(""","allowDownloads":$off""").downloadsAllowed)
        }
        for (on in listOf("1", "true", "\"1\"", "\"true\"")) {
            assertTrue(on, manifest(""","checkValidLossless":$on""").requiresLosslessOutput)
        }
    }

    @Test
    fun `an unreadable value falls back to the default rather than flipping`() {
        val m = manifest(""","allowDownloads":"sometimes","checkValidLossless":null""")
        assertTrue(m.downloadsAllowed)
        assertFalse(m.requiresLosslessOutput)
    }

    @Test
    fun `quality options carry their labels and fall back to the value`() {
        val m = manifest(
            ""","settings":[{"key":"atmos","options":[{"value":"stereo"},{"value":"auto"}]},
                {"key":"quality","options":[{"value":"max","label":"MAX"},{"value":"hires"},{"value":320,"label":{"odd":1}}]}]""",
        )
        assertEquals(
            listOf(AddonQualityOption("max", "MAX"), AddonQualityOption("hires", "hires"), AddonQualityOption("320", "320")),
            m.qualityOptions,
        )
    }

    @Test
    fun `a quality setting with nothing to choose between offers no options`() {
        assertEquals(emptyList<AddonQualityOption>(), manifest("").qualityOptions)
        assertEquals(
            emptyList<AddonQualityOption>(),
            manifest(""","settings":[{"key":"quality","options":[{"value":"max"},{"value":"max"},{"label":"no value"}]}]""").qualityOptions,
        )
    }

    @Test
    fun `a source stored before quality options existed still reads`() {
        val stored = json.decodeFromString(SourceConfig.serializer(), """{"id":"a","kind":"ADDON","baseUrl":"https://x"}""")
        assertEquals(emptyList<AddonQualityOption>(), stored.qualityOptions)
        assertNull(stored.pickedQuality)
    }

    @Test
    fun `cables qualify whatever bluetooth is doing`() {
        for (type in listOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
        )) {
            assertTrue("$type", LosslessOutput.decide(setOf(type, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), "SBC").capable)
        }
    }

    @Test
    fun `bluetooth qualifies on LDAC, LHDC, aptx lossless and samsung UHQ`() {
        val a2dp = setOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        // High-bitrate codecs keep checkValidLossless addons available.
        for (codec in listOf("aptX Lossless", "LDAC", "LHDC V5", "LHDC V3", "SSC UHQ", "Samsung UHQ")) {
            val state = LosslessOutput.decide(a2dp, codec, 96_000, bluetoothActive = true)
            assertTrue(codec, state.capable)
            assertEquals(codec, LosslessOutput.Kind.BLUETOOTH, state.via)
        }
        for (codec in listOf("SBC", "AAC", "aptX", "aptX HD", "aptX Adaptive", "LC3", "Opus")) {
            val state = LosslessOutput.decide(a2dp, codec, 96_000, bluetoothActive = true)
            assertFalse(codec, state.capable)
            assertEquals(codec, state.bluetoothCodec)
        }
    }

    @Test
    fun `samsung family names count only in UHQ territory`() {
        val a2dp = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        // Named for the family alone: UHQ is the only Samsung mode at 88.2 kHz+.
        for (codec in listOf("SSC", "Samsung Seamless Codec", "Samsung Scalable")) {
            assertTrue(codec, LosslessOutput.decide(a2dp, codec, 96_000, bluetoothActive = true).capable)
            assertFalse(codec, LosslessOutput.decide(a2dp, codec, 48_000, bluetoothActive = true).capable)
        }
        // A high rate alone proves nothing for anyone else's lossy codec.
        assertFalse(LosslessOutput.decide(a2dp, "aptX Adaptive", 96_000, bluetoothActive = true).capable)
    }

    @Test
    fun `an unnamed bluetooth codec is reported, not guessed`() {
        val state = LosslessOutput.decide(
            setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP),
            null,
            bluetoothActive = true,
        )
        assertFalse(state.capable)
        assertTrue(state.bluetoothCodecUnknown)
    }

    private val configsBefore = SourceRegistry.configs.value

    @After
    fun tearDown() {
        LosslessOutput.forcedForTest = null
        SourceRegistry.configs.value = configsBefore
    }

    @Test
    fun `the phone speaker alone does not qualify`() {
        assertEquals(LosslessOutput.State(), LosslessOutput.decide(setOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), null))
    }

    @Test
    fun `lossless quality options require lossless output while explicitly lossy options do not`() {
        val losslessOptions = listOf(
            AddonQualityOption("auto", "Best Available · Auto"),
            AddonQualityOption("max", "Max · Hi-Res"),
            AddonQualityOption("high", "High · Lossless"),
            AddonQualityOption("atmos", "Dolby Atmos · Spatial"),
            AddonQualityOption("hires", "24-bit / 96 kHz"),
            AddonQualityOption("studio", "96 kHz"),
            AddonQualityOption("flac", "FLAC"),
            AddonQualityOption("high", "High"),
        )
        for (option in losslessOptions) {
            assertFalse("$option should not be lossy", option.isExplicitlyLossy)
            val cfg = SourceConfig(
                kind = SourceKind.ADDON,
                baseUrl = "https://addon.example",
                qualityOptions = listOf(option),
            )
            assertTrue("$option should require lossless output", cfg.requiresLosslessOutput)
        }

        val lossyOptions = listOf(
            AddonQualityOption("low", "Low · 320 kbps"),
            AddonQualityOption("low", "Low"),
            AddonQualityOption("320", "320 kbps"),
            AddonQualityOption("high", "High · 320 kbps AAC"),
            AddonQualityOption("mp3_320", "Best MP3 (320 kbps)"),
            AddonQualityOption("normal", "Normal"),
            AddonQualityOption("128", "MP3 128"),
        )
        for (option in lossyOptions) {
            assertTrue("$option should be lossy", option.isExplicitlyLossy)
            val cfg = SourceConfig(
                kind = SourceKind.ADDON,
                baseUrl = "https://addon.example",
                qualityOptions = listOf(option),
            )
            assertFalse("$option without checkValidLossless should not require lossless output", cfg.requiresLosslessOutput)
            assertTrue(
                "$option with checkValidLossless must still require lossless output",
                cfg.copy(checkValidLossless = true).requiresLosslessOutput,
            )
        }
    }

    @Test
    fun `source registry gates lossless addons on output capability for playback and downloads`() {
        val losslessAddon = SourceConfig(
            kind = SourceKind.ADDON,
            baseUrl = "https://lossless.example",
            label = "Serein · Ephemera",
            qualityOptions = listOf(
                AddonQualityOption("auto", "Best Available · Auto"),
                AddonQualityOption("low", "Low · 320 kbps"),
            ),
        )
        val youtube = SourceConfig(kind = SourceKind.YOUTUBE)

        SourceRegistry.configs.value = emptyList()
        SourceRegistry.add(losslessAddon)
        SourceRegistry.add(youtube)

        LosslessOutput.forcedForTest = false
        assertTrue(losslessAddon.awaitsLosslessOutput)
        assertEquals(listOf(youtube.id), SourceRegistry.active().map { it.configId })
        assertEquals(listOf(youtube.id), SourceRegistry.activeForDownload().map { it.configId })
        assertFalse(SourceRegistry.permitsForPlayback(losslessAddon.id, AudioQuality.LOSSLESS))
        assertEquals(
            listOf(losslessAddon.id to SourceRegistry.DownloadExclusion.NEEDS_LOSSLESS_OUTPUT),
            SourceRegistry.addonsLeftOutOfDownloads().map { (c, why) -> c.id to why },
        )

        LosslessOutput.forcedForTest = true
        assertFalse(losslessAddon.awaitsLosslessOutput)
        assertEquals(listOf(losslessAddon.id, youtube.id), SourceRegistry.active().map { it.configId })
        assertEquals(listOf(losslessAddon.id, youtube.id), SourceRegistry.activeForDownload().map { it.configId })
        assertTrue(SourceRegistry.permitsForPlayback(losslessAddon.id, AudioQuality.LOSSLESS))
        assertTrue(SourceRegistry.addonsLeftOutOfDownloads().isEmpty())
    }
}
