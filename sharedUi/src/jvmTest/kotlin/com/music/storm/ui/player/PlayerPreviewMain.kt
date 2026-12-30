package com.music.storm.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.music.storm.data.canvas.CanvasArtwork
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.lyrics.LyricWord
import com.music.storm.data.lyrics.LyricsSource
import com.music.storm.data.model.LikeStatus
import com.music.storm.data.model.Song
import com.music.storm.data.settings.AudioQuality
import com.music.storm.data.settings.LastPlayerScreen
import com.music.storm.data.settings.LibrarySort
import com.music.storm.data.settings.MixBlend
import com.music.storm.data.settings.MixTransitionView
import com.music.storm.data.settings.PlayerTheme
import com.music.storm.data.settings.SmartAnalysis
import com.music.storm.data.settings.TransitionWindow
import com.music.storm.playback.PlaybackPosition
import com.music.storm.ui.AppUi
import com.music.storm.ui.AppUiHost
import com.music.storm.ui.LyricsProviderState
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Standalone phone-sized Windows desktop preview for Storm's shared Now Playing UI.
 *
 * Launch with:
 *   ./gradlew :sharedUi:runPlayerPreview
 */
fun main() {
    val previewSettings = PreviewPlayerSettings()
    val previewHost = PreviewPlayerHost(previewSettings)
    PlayerPlatform.install(previewHost)
    AppUi.install(PreviewAppUiHost())

    application {
        var landscapeMode by remember { mutableStateOf(false) }
        val windowState = rememberWindowState(size = DpSize(412.dp, 915.dp))
        LaunchedEffect(landscapeMode) {
            windowState.size = if (landscapeMode) DpSize(915.dp, 480.dp) else DpSize(412.dp, 915.dp)
        }
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = if (landscapeMode) "Storm Player Preview (Landscape 915×480)" else "Storm Player Preview (412×915)",
            onPreviewKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    PlayerBack.dispatch()
                } else {
                    false
                }
            },
        ) {
            MaterialTheme(colorScheme = darkColorScheme()) {
                PlayerPreviewApp(
                    settings = previewSettings,
                    landscapeMode = landscapeMode,
                    onToggleLandscape = { landscapeMode = !landscapeMode },
                )
            }
        }
    }
}

@Composable
private fun PlayerPreviewApp(
    settings: PreviewPlayerSettings,
    landscapeMode: Boolean,
    onToggleLandscape: () -> Unit,
) {
    val tracks = remember { sampleTracks() }
    var queue by remember { mutableStateOf(tracks) }
    var queueIndex by remember { mutableIntStateOf(0) }
    val currentSong = queue.getOrElse(queueIndex) { tracks.first() }
    val durationMs = 214_000L

    var isPlaying by remember { mutableStateOf(true) }
    var likeStatus by remember { mutableStateOf(LikeStatus.LIKE) }
    var repeatMode by remember { mutableIntStateOf(RepeatModes.OFF) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var autoplayEnabled by remember { mutableStateOf(true) }
    var lyricsOffsetOpen by remember { mutableStateOf(false) }
    var activeLyricsSource by remember { mutableStateOf(LyricsSource.LYRICS_PLUS) }

    val position = remember { PlaybackPosition() }
    val lyrics = remember(currentSong.videoId) { sampleLyrics() }

    // Advance the mock playhead smoothly when playing.
    LaunchedEffect(isPlaying, currentSong.videoId) {
        while (isPlaying) {
            val next = (position.positionMs + 100L).let { if (it >= durationMs) 0L else it }
            position.report(next, isPlaying = true)
            delay(100L)
        }
        position.report(position.positionMs, isPlaying = false)
    }

    val fullBleed by settings.fullBleedArtwork.collectAsState()
    val hideVolume by settings.hideVolumeBar.collectAsState()
    val lyricsShader by settings.lyricsShaderEnabled.collectAsState()
    val lyricsShaderBg by settings.lyricsShaderBackgroundEnabled.collectAsState()
    val rocklyFlow by settings.rocklyFlowEnabled.collectAsState()
    val reduceBlur by settings.reduceDynamicBlur.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C)),
    ) {
        // Compact preview control strip for quick live toggles.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(Color(0xFF141418))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PreviewChip(
                label = "Track ${queueIndex + 1}/${queue.size}",
                active = false,
                onClick = {
                    queueIndex = (queueIndex + 1) % queue.size
                    position.seeks++
                    position.report(0L, isPlaying = isPlaying)
                },
            )
            PreviewChip(
                label = "Dots",
                active = false,
                onClick = {
                    position.seeks++
                    position.report(14_200L, isPlaying = true)
                    isPlaying = true
                },
            )
            PreviewChip("Landscape", landscapeMode, onToggleLandscape)
            PreviewChip("Bleed", fullBleed) { settings.fullBleedArtwork.value = !fullBleed }
            PreviewChip("Vol", !hideVolume) { settings.hideVolumeBar.value = !hideVolume }
            PreviewChip("LyricFX", lyricsShader) { settings.lyricsShaderEnabled.value = !lyricsShader }
            PreviewChip("ShaderBG", lyricsShaderBg) { settings.lyricsShaderBackgroundEnabled.value = !lyricsShaderBg }
            PreviewChip("Rockly", rocklyFlow) { settings.rocklyFlowEnabled.value = !rocklyFlow }
            PreviewChip("LowBlur", reduceBlur) { settings.reduceDynamicBlur.value = !reduceBlur }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            NowPlayingScreen(
                song = currentSong,
                isPlaying = isPlaying,
                isLoading = false,
                position = position,
                durationMs = durationMs,
                audioVersionSwitching = false,
                qualityUpgraded = true,
                queue = queue,
                queueIndex = queueIndex,
                hasPrevious = true,
                hasNext = true,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                autoplayEnabled = autoplayEnabled,
                signedIn = true,
                accountName = "Preview",
                likeStatus = likeStatus,
                onToggleLike = {
                    likeStatus = if (likeStatus == LikeStatus.LIKE) LikeStatus.INDIFFERENT else LikeStatus.LIKE
                },
                onPlayPause = { isPlaying = !isPlaying },
                onNext = {
                    queueIndex = (queueIndex + 1) % queue.size
                    position.seeks++
                    position.report(0L, isPlaying = isPlaying)
                },
                onPrevious = {
                    if (position.positionMs > 3_000L) {
                        position.seeks++
                        position.report(0L, isPlaying = isPlaying)
                    } else {
                        queueIndex = (queueIndex - 1 + queue.size) % queue.size
                        position.seeks++
                        position.report(0L, isPlaying = isPlaying)
                    }
                },
                previousRestarts = { position.positionMs > 3_000L },
                currentPlaybackSong = { currentSong },
                onBlockedControl = {},
                onSeek = { ms ->
                    position.seeks++
                    position.report(ms.coerceIn(0L, durationMs), isPlaying = isPlaying)
                },
                onSeekFraction = { frac ->
                    val target = (frac.coerceIn(0f, 1f) * durationMs).toLong()
                    position.seeks++
                    position.report(target, isPlaying = isPlaying)
                },
                onToggleShuffle = { shuffleEnabled = !shuffleEnabled },
                onCycleRepeat = { repeatMode = (repeatMode + 1) % 3 },
                onToggleAutoplay = { autoplayEnabled = !autoplayEnabled },
                onJumpTo = { idx ->
                    if (idx in queue.indices) {
                        queueIndex = idx
                        position.seeks++
                        position.report(0L, isPlaying = isPlaying)
                    }
                },
                onRemoveFromQueue = { idx ->
                    if (queue.size > 1 && idx in queue.indices) {
                        queue = queue.toMutableList().apply { removeAt(idx) }
                        if (queueIndex >= queue.size) queueIndex = queue.lastIndex
                    }
                },
                onMoveInQueue = { from, to ->
                    if (from in queue.indices && to in queue.indices) {
                        val mutable = queue.toMutableList()
                        val item = mutable.removeAt(from)
                        mutable.add(to, item)
                        queue = mutable
                        if (queueIndex == from) queueIndex = to
                    }
                },
                onClearQueue = {
                    queue = listOf(currentSong)
                    queueIndex = 0
                },
                onOpenMenu = {},
                onOpenAlbum = {},
                onOpenArtist = { _, _ -> },
                onOpenPlaybackSource = {},
                onListenTogether = {},
                lyrics = lyrics,
                lyricsSource = activeLyricsSource,
                lyricsProviderStates = mapOf(
                    LyricsSource.LYRICS_PLUS to LyricsProviderState.FOUND,
                    LyricsSource.LASTWAVE to LyricsProviderState.FOUND,
                    LyricsSource.SPICY_LYRICS to LyricsProviderState.FOUND,
                    LyricsSource.LRCLIB to LyricsProviderState.FOUND,
                ),
                onSelectLyricsProvider = { activeLyricsSource = it },
                lyricsUnavailable = false,
                lyricsOffsetOpen = lyricsOffsetOpen,
                onDismissLyricsOffset = { lyricsOffsetOpen = false },
                windowWidth = maxWidth,
                windowHeight = maxHeight,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PreviewChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFF3A7AFE) else Color(0xFF24242B))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

private fun sampleTracks(): List<Song> = listOf(
    Song(
        videoId = "preview-1",
        title = "Midnight City",
        artist = "M83",
        thumbnailUrl = "https://picsum.photos/seed/storm-midnight/800/800",
        durationText = "3:34",
        albumName = "Hurry Up, We're Dreaming",
    ),
    Song(
        videoId = "preview-2",
        title = "Blinding Lights",
        artist = "The Weeknd",
        thumbnailUrl = "https://picsum.photos/seed/storm-neon/800/800",
        durationText = "3:20",
        albumName = "After Hours",
    ),
    Song(
        videoId = "preview-3",
        title = "Resonance",
        artist = "HOME",
        thumbnailUrl = "https://picsum.photos/seed/storm-sunset/800/800",
        durationText = "3:32",
        albumName = "Odyssey",
    ),
)

private fun sampleLyrics(): List<LyricLine> = listOf(
    LyricLine(timeMs = 0L, text = "", sungUntilMs = 4_000L),
    wordLine(4_000L, 8_600L, "Waiting in a car, waiting for a ride in the dark"),
    wordLine(9_000L, 14_000L, "The night city grows, look and see her eyes, they glow"),
    LyricLine(timeMs = 14_200L, text = "", sungUntilMs = 18_800L),
    wordLine(19_000L, 24_200L, "Drinking in the lounge, following the neon signs"),
    wordLine(24_600L, 30_200L, "Waiting for a roar, looking at the mutating skyline"),
    LyricLine(timeMs = 30_500L, text = "", sungUntilMs = 35_000L),
    wordLine(35_200L, 41_000L, "The city is my church, it wraps me in the sparkling twilight"),
    wordLine(41_500L, 47_000L, "Waiting in a car, waiting for the right time"),
    wordLine(47_500L, 53_500L, "Waiting in a car, waiting for the right time"),
)

private fun wordLine(startMs: Long, endMs: Long, text: String): LyricLine {
    val parts = text.split(" ")
    val step = ((endMs - startMs) / parts.size.coerceAtLeast(1)).coerceAtLeast(120L)
    val words = parts.mapIndexed { i, word ->
        val wStart = startMs + i * step
        val wEnd = (wStart + step - 20L).coerceAtMost(endMs)
        LyricWord(
            startMs = wStart,
            endMs = wEnd,
            text = if (i < parts.lastIndex) "$word " else word,
        )
    }
    return LyricLine(
        timeMs = startMs,
        text = text,
        words = words,
        sungUntilMs = endMs,
    )
}

private class PreviewPlayerSettings : PlayerSettingsSource {
    override val animatedCanvas = MutableStateFlow(false)
    override val disableArtistVideo = MutableStateFlow(false)
    override val audioQualityCellular = MutableStateFlow(AudioQuality.HIGH)
    override val audioQualityWifi = MutableStateFlow(AudioQuality.LOSSLESS)
    override val canvasOverCellular = MutableStateFlow(true)
    override val fullBleedArtwork = MutableStateFlow(true)
    override val portraitCoverArt = MutableStateFlow(false)
    override val showTotalDuration = MutableStateFlow(true)
    override val hideSongStatus = MutableStateFlow(false)
    override val hideLyricsPreview = MutableStateFlow(false)
    override val showQueueHistory = MutableStateFlow(true)
    override val hideVolumeBar = MutableStateFlow(false)
    override val hidePlayerHandle = MutableStateFlow(false)
    override val keepScreenOn = MutableStateFlow(false)
    override val hideStatusBar = MutableStateFlow(false)
    override val lastPlayerScreen = MutableStateFlow(LastPlayerScreen.MAIN)
    override val playerTheme = MutableStateFlow(PlayerTheme.DEFAULT)
    override val lyricsBlur = MutableStateFlow(true)
    override val lyricsShaderEnabled = MutableStateFlow(true)
    override val lyricsShaderBackgroundEnabled = MutableStateFlow(false)
    override val rocklyFlowEnabled = MutableStateFlow(false)
    override val lyricsOffsetMs = MutableStateFlow(0)
    override val lyricsSourceOrder = MutableStateFlow(LyricsSource.entries)
    override val meteredConnection = MutableStateFlow<Boolean?>(false)
    override val streamCeilingOverride = MutableStateFlow<AudioQuality?>(null)
    override val preferUsbDac = MutableStateFlow(false)
    override val disableSpotifyCanvas = MutableStateFlow(false)
    override val prioritizeSpotifyCanvas = MutableStateFlow(false)
    override val reduceAnimation = MutableStateFlow(false)
    override val reduceDynamicBlur = MutableStateFlow(false)
    override val disableBlendEffects = MutableStateFlow(false)
    override val showNerdStats = MutableStateFlow(false)
    override val showBestPart = MutableStateFlow(false)
    override val showListenTogetherButton = MutableStateFlow(true)
    override val smartAnalysis = MutableStateFlow(SmartAnalysis())
    override val automixDetail = MutableStateFlow<String?>(null)
    override val automixCooling = MutableStateFlow(false)
    override val smartFadeEnabled = MutableStateFlow(false)
    override val smartMixInProgress = MutableStateFlow(false)
    override val smartMixBlend = MutableStateFlow<MixBlend?>(null)
    override val smartMixView = MutableStateFlow<MixTransitionView?>(null)
    override val smartMixProgress = MutableStateFlow(0f)
    override val smartMixPreview = MutableStateFlow<MixTransitionView?>(null)
    override val smartTransitionWindow = MutableStateFlow<TransitionWindow?>(null)
    override val spotifyCanvasAutoHide = MutableStateFlow(false)
    override val syncedLyrics = MutableStateFlow(true)
    override val translationLanguage = MutableStateFlow("en")
    override val versionAlignmentInProgress = MutableStateFlow(false)
    override val karaokeFeature = MutableStateFlow(true)
    override val karaokeEnabled = MutableStateFlow(false)
    override val karaokeMix = MutableStateFlow(KaraokeMix())
    override val karaokeStatus = MutableStateFlow(KaraokeStatus.Off)
    override val karaokeProgress = MutableStateFlow(1f)
    override val karaokeEngineMode = MutableStateFlow(0)
    override val karaokeUnsupported = MutableStateFlow(false)

    override fun setLastPlayerScreen(value: LastPlayerScreen) {
        lastPlayerScreen.value = value
    }

    override fun setLyricsOffsetMs(value: Int) {
        lyricsOffsetMs.value = value.coerceIn(MIN_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS)
    }

    override fun setKaraokeEnabled(on: Boolean) {
        karaokeEnabled.value = on
        karaokeStatus.value = if (on) KaraokeStatus.Singing else KaraokeStatus.Off
        karaokeProgress.value = if (on) 1f else 0f
    }

    override fun setKaraokeEngineMode(mode: Int) {
        karaokeEngineMode.value = mode
    }

    override fun setKaraokeLevel(stem: KaraokeStem, value: Float) {
        val current = karaokeMix.value
        karaokeMix.value = when (stem) {
            KaraokeStem.Vocals -> current.copy(vocals = value)
            KaraokeStem.Drums -> current.copy(drums = value)
            KaraokeStem.Bass -> current.copy(bass = value)
            KaraokeStem.Other -> current.copy(other = value)
        }
    }

    override fun setMixViewOpen(open: Boolean) = Unit
}

private class PreviewPlayerHost(
    override val settings: PlayerSettingsSource,
) : PlayerHost {
    override fun cachedCanvas(song: Song): CanvasArtwork? = null
    override suspend fun canvasFor(song: Song): CanvasArtwork? = null

    @Composable
    override fun CanvasVideo(spec: CanvasVideoSpec, modifier: Modifier) = Unit

    @Composable
    override fun rememberRemoteArtworkUrl(song: Song?): String? = song?.thumbnailUrl

    override val volume: SystemVolume = object : SystemVolume {
        override val level = MutableStateFlow(0.75f)
        override fun set(level: Float) {
            this.level.value = level.coerceIn(0f, 1f)
        }
        override fun refresh() = Unit
    }

    @Composable
    override fun rememberAudioOutputs(): List<AudioOutputDevice> = listOf(
        AudioOutputDevice(1, "Storm Desktop Preview", AudioOutputKind.PHONE, isActive = true),
        AudioOutputDevice(2, "Studio USB DAC", AudioOutputKind.USB, isActive = false),
        AudioOutputDevice(3, "AirPods Pro", AudioOutputKind.BLUETOOTH, isActive = false, form = BluetoothForm.BUDS),
    )

    @Composable
    override fun rememberOutputPicker(onOpen: () -> Unit): () -> Unit = onOpen

    override fun selectAudioOutput(id: Int?) = Unit

    override val outputFormat: StateFlow<OutputFormatUi> = MutableStateFlow(
        OutputFormatUi(summary = "24-bit FLAC · 96 kHz", bitPerfect = true),
    )

    override val party: StateFlow<PartyUi> = MutableStateFlow(PartyUi())

    override suspend fun translateLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsTranslationResult {
        delay(220)
        return LyricsTranslationResult.Translated(
            lines.map { line ->
                if (line.isGap) line
                else line.copy(text = "Esperando en el coche · ${line.text.take(26)}", words = emptyList())
            },
        )
    }

    override suspend fun romanizeLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsRomanizationResult {
        delay(220)
        return LyricsRomanizationResult.Romanized(
            lines.map { line ->
                if (line.isGap) line
                else line.copy(text = line.text.lowercase().replace(",", " ·"), words = emptyList())
            },
        )
    }

    override fun showMessage(message: String) {
        println("[Storm Preview] $message")
    }

    @Composable
    override fun AudioPipelineDialog(hazeState: HazeState, isPlaying: Boolean, onDismiss: () -> Unit) = Unit
}

private class PreviewAppUiHost : AppUiHost {
    override val swipeToPlayNext = MutableStateFlow(false)
    override val pinnedPlaylists = MutableStateFlow<List<String>>(emptyList())
    override val librarySort = MutableStateFlow(LibrarySort.entries.first())

    @Composable
    override fun downloadedIds(): Set<String> = emptySet()
}
