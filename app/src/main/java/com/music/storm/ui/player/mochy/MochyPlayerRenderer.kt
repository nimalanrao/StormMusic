package com.music.storm.ui.player.mochy

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil3.compose.AsyncImage
import com.music.storm.data.NerdStats
import com.music.storm.data.lyrics.LyricLine
import com.music.storm.data.model.LikeStatus
import com.music.storm.data.model.Song
import com.music.storm.data.mochy.MochyAlign
import com.music.storm.data.mochy.MochyBlockStyle
import com.music.storm.data.mochy.MochyMenuSide
import com.music.storm.data.mochy.MochySkinBackground
import com.music.storm.data.mochy.MochySkinBlock
import com.music.storm.data.mochy.MochySkinColor
import com.music.storm.data.mochy.MochySkinCondition
import com.music.storm.data.mochy.MochySkinParser
import com.music.storm.data.mochy.MochySkinText
import com.music.storm.data.mochy.MochyStyleEntry
import com.music.storm.data.mochy.MochyThemeRegistry
import com.music.storm.playback.PlaybackPosition
import com.music.storm.playback.audio.LiveAudioSpectrum
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val DECLARED_UNIFORM = Regex("""\buniform\s+\w+\s+(\w+)\s*[;\[]""")

private class MochyPulseState {
    var timeSec = 0f
    var bass = 0f
    var mid = 0f
    var treble = 0f
    var level = 0f
    val bands = FloatArray(32)
    var tick by mutableLongStateOf(0L)
}

private class MochyRenderContext(
    val entry: MochyStyleEntry,
    val song: Song,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val likeStatus: LikeStatus,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean,
    val volume: Float,
    val lyrics: List<LyricLine>?,
    val queue: List<Song>,
    val currentQueueIndex: Int,
    val values: Map<String, String>,
    val fontFamily: FontFamily?,
    val accent: Color,
    val coverTint: Color,
    val pulse: MochyPulseState,
    val preview: Boolean,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onVolumeChange: (Float) -> Unit,
    val onToggleLike: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onOpenMenu: () -> Unit,
    val onOpenCustomise: () -> Unit,
    val onDismiss: () -> Unit,
    val onPlayQueueIndex: (Int) -> Unit,
    val isDownloaded: Boolean,
    val onDownload: () -> Unit,
    val onShare: () -> Unit,
    val onOpenLyricsSheet: () -> Unit,
    val onOpenQueueSheet: () -> Unit,
    val onOpenArtist: () -> Unit,
    val onOpenAlbum: () -> Unit,
    val onOpenEqualizer: () -> Unit,
    val onOpenSleepTimer: () -> Unit,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    fun resolveColor(color: MochySkinColor?, default: Color = Color.White): Color {
        if (color == null) return default
        return when (color) {
            is MochySkinColor.Fixed -> color.color
            is MochySkinColor.Setting -> {
                val raw = values[color.key]
                raw?.let { MochySkinParser.parseHexColor(it) } ?: resolveColor(color.fallback, default)
            }
            is MochySkinColor.Token -> when (color.name) {
                "ink", "text" -> Color.White
                "inksoft", "textsoft" -> Color.White.copy(alpha = 0.68f)
                "played" -> accent
                "remaining" -> Color.White.copy(alpha = 0.24f)
                "chip" -> Color.White.copy(alpha = 0.14f)
                "cover" -> coverTint
                "accent" -> accent
                "transparent" -> Color.Transparent
                else -> default
            }
        }
    }

    fun evaluateCondition(cond: MochySkinCondition?): Boolean {
        if (cond == null) return true
        val actual: Boolean = when (cond.key.lowercase()) {
            "@playing" -> isPlaying
            "@paused" -> !isPlaying
            "@liked" -> likeStatus == LikeStatus.LIKE
            "@shuffle" -> shuffleEnabled
            "@repeat" -> repeatMode != Player.REPEAT_MODE_OFF
            "@repeatone" -> repeatMode == Player.REPEAT_MODE_ONE
            "@lyrics" -> !lyrics.isNullOrEmpty()
            "@singing" -> isPlaying && !lyrics.isNullOrEmpty()
            "@hasnext" -> hasNext
            "@hasprev" -> hasPrevious
            "@lossless" -> NerdStats.current.value?.bitDepth?.let { it >= 16 } == true
            "@landscape" -> false
            "@about" -> false
            else -> {
                val v = values[cond.key] ?: ""
                if (cond.expected != null) {
                    v.equals(cond.expected, ignoreCase = true)
                } else {
                    v.equals("true", ignoreCase = true) || v == "1" || (v.isNotBlank() && !v.equals("false", ignoreCase = true) && v != "0")
                }
            }
        }
        return if (cond.negated) !actual else actual
    }

    fun expandTemplate(template: String): String {
        if (!template.contains('{')) return template
        var out = template
            .replace("{title}", song.title)
            .replace("{artist}", song.artist)
            .replace("{album}", song.albumName.orEmpty())
            .replace("{elapsed}", formatMs(positionMs))
            .replace("{remaining}", "-${formatMs((durationMs - positionMs).coerceAtLeast(0L))}")
            .replace("{length}", formatMs(durationMs))
            .replace("{percent}", "${(progress * 100f).roundToInt()}%")
            .replace("{volume}", "${(volume * 100f).roundToInt()}%")

        if (out.contains("{time}") || out.contains("{clock}") || out.contains("{date}")) {
            val now = Date()
            out = out
                .replace("{time}", SimpleDateFormat("HH:mm", Locale.getDefault()).format(now))
                .replace("{clock}", SimpleDateFormat("HH:mm", Locale.getDefault()).format(now))
                .replace("{date}", SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now))
                .replace("{shortDate}", SimpleDateFormat("MMM d", Locale.getDefault()).format(now))
        }

        if (out.contains("{line}") || out.contains("{nextLine}") || out.contains("{prevLine}")) {
            val lines = lyrics.orEmpty()
            val idx = lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(-1)
            val cur = lines.getOrNull(idx)?.text.orEmpty()
            val next = lines.getOrNull(idx + 1)?.text.orEmpty()
            val prev = lines.getOrNull(idx - 1)?.text.orEmpty()
            out = out
                .replace("{line}", cur)
                .replace("{nextLine}", next)
                .replace("{prevLine}", prev)
        }

        if (out.contains("{codec}") || out.contains("{khz}") || out.contains("{kbps}") || out.contains("{bits}") || out.contains("{quality}")) {
            val stats = NerdStats.current.value
            val codec = stats?.mimeType?.substringAfter('/')?.uppercase()?.ifBlank { "OPUS" } ?: "AUDIO"
            val khz = stats?.sampleRateHz?.takeIf { it > 0 }?.let { "${"%.1f".format(it / 1000f)} kHz" } ?: ""
            val kbps = stats?.bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" } ?: ""
            val bits = stats?.bitDepth?.takeIf { it > 0 }?.let { "$it-bit" } ?: ""
            val quality = listOf(codec, bits, khz, kbps).filter { it.isNotBlank() }.joinToString(" · ")
            out = out
                .replace("{codec}", codec)
                .replace("{khz}", khz)
                .replace("{kbps}", kbps)
                .replace("{bits}", bits)
                .replace("{quality}", quality)
        }

        if (out.contains("{next") || out.contains("{prev") || out.contains("{queue")) {
            val nextSong = queue.getOrNull(currentQueueIndex + 1)
            val prevSong = queue.getOrNull(currentQueueIndex - 1)
            out = out
                .replace("{next}", nextSong?.title.orEmpty())
                .replace("{nextArtist}", nextSong?.artist.orEmpty())
                .replace("{prev}", prevSong?.title.orEmpty())
                .replace("{prevArtist}", prevSong?.artist.orEmpty())
                .replace("{queueSize}", queue.size.toString())
                .replace("{queuePosition}", (currentQueueIndex + 1).coerceAtLeast(1).toString())
                .replace("{queueLeft}", (queue.size - currentQueueIndex - 1).coerceAtLeast(0).toString())
            for (n in 2..5) {
                if (out.contains("{next$n}")) {
                    out = out.replace("{next$n}", queue.getOrNull(currentQueueIndex + n)?.title.orEmpty())
                }
            }
        }

        if (out.contains("{\$")) {
            values.forEach { (k, v) ->
                out = out.replace("{\$$k}", v)
            }
        }
        return out
    }

    fun resolveImageModel(raw: String?): Any? {
        if (raw.isNullOrBlank()) return null
        return when (raw.trim()) {
            "{cover}" -> song.thumbnailUrl
            "{prevCover}" -> queue.getOrNull(currentQueueIndex - 1)?.thumbnailUrl
            "{nextCover}" -> queue.getOrNull(currentQueueIndex + 1)?.thumbnailUrl
            else -> MochyThemeRegistry.resolveAssetModel(entry.manifest, raw)
        }
    }

    fun runAction(action: String, toggleKey: String? = null, setKey: String? = null, setValue: String? = null) {
        if (preview) return
        if (!toggleKey.isNullOrBlank()) {
            val cur = values[toggleKey].equals("true", ignoreCase = true)
            MochyThemeRegistry.setSettingValue(entry.moduleId, toggleKey, (!cur).toString())
            return
        }
        if (!setKey.isNullOrBlank() && setValue != null) {
            MochyThemeRegistry.setSettingValue(entry.moduleId, setKey, setValue)
            return
        }
        when (action.lowercase()) {
            "playpause", "play", "pause" -> onPlayPause()
            "next" -> onNext()
            "prev", "previous" -> onPrevious()
            "like", "favorite", "star" -> onToggleLike()
            "shuffle" -> onToggleShuffle()
            "repeat" -> onCycleRepeat()
            "forward", "forward10" -> onSeek((positionMs + 10_000L).coerceAtMost(durationMs))
            "forward30" -> onSeek((positionMs + 30_000L).coerceAtMost(durationMs))
            "rewind", "back10" -> onSeek((positionMs - 10_000L).coerceAtLeast(0L))
            "rewind30" -> onSeek((positionMs - 30_000L).coerceAtLeast(0L))
            "restart" -> onSeek(0L)
            "more", "othermenu", "menu" -> onOpenMenu()
            "customise", "customize" -> onOpenCustomise()
            "close", "dismiss" -> onDismiss()
            "lyrics" -> onOpenLyricsSheet()
            "queue", "upnext" -> onOpenQueueSheet()
            "download" -> onDownload()
            "share" -> onShare()
            "artist" -> onOpenArtist()
            "album" -> onOpenAlbum()
            "equalizer", "eq" -> onOpenEqualizer()
            "sleeptimer", "sleep" -> onOpenSleepTimer()
            "volumeup" -> onVolumeChange((volume + 0.1f).coerceIn(0f, 1f))
            "volumedown" -> onVolumeChange((volume - 0.1f).coerceIn(0f, 1f))
            "mute" -> onVolumeChange(if (volume > 0.01f) 0f else 0.6f)
        }
    }
}

/**
 * 1:1 Mochy-Music player theme renderer intertwined directly with Storm's playback engine.
 */
@OptIn(UnstableApi::class)
@Composable
fun MochyPlayerScreen(
    entry: MochyStyleEntry,
    song: Song,
    isPlaying: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    likeStatus: LikeStatus,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    hasNext: Boolean,
    hasPrevious: Boolean,
    volume: Float,
    lyrics: List<LyricLine>?,
    queue: List<Song>,
    currentQueueIndex: Int,
    accentColor: Color,
    preview: Boolean = false,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    onVolumeChange: (Float) -> Unit = {},
    onToggleLike: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenCustomise: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onPlayQueueIndex: (Int) -> Unit = {},
    isDownloaded: Boolean = false,
    onDownload: () -> Unit = {},
    onShare: () -> Unit = {},
    onOpenArtist: () -> Unit = {},
    onOpenAlbum: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    val allSettingValues by MochyThemeRegistry.settingValues.collectAsStateWithLifecycle()
    val values = remember(entry, allSettingValues) {
        MochyThemeRegistry.valuesFor(entry.moduleId, entry.manifest, entry.variantValues)
    }
    val fontFamily = remember(entry.manifest) { MochyThemeRegistry.fontFamilyFor(entry.manifest) }
    val pulse = remember { MochyPulseState() }
    val needsPulse = !preview && (entry.player.usesMotion || entry.player.usesAudio)

    LaunchedEffect(needsPulse, isPlaying, song.videoId) {
        if (!needsPulse) return@LaunchedEffect
        var lastNanos = -1L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos < 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                pulse.timeSec += dt
                val heard = isPlaying && LiveAudioSpectrum.instance.read(position.positionMs, pulse.bands)
                if (heard) {
                    var b = 0f; var m = 0f; var t = 0f
                    for (i in 0..5) b += pulse.bands[i]
                    for (i in 6..17) m += pulse.bands[i]
                    for (i in 18..31) t += pulse.bands[i]
                    pulse.bass = (b / 6f).coerceIn(0f, 1f)
                    pulse.mid = (m / 12f).coerceIn(0f, 1f)
                    pulse.treble = (t / 14f).coerceIn(0f, 1f)
                    pulse.level = (pulse.bass * 0.5f + pulse.mid * 0.35f + pulse.treble * 0.15f).coerceIn(0f, 1f)
                } else if (isPlaying) {
                    val s = (sin(pulse.timeSec * 3.8f) + 1f) * 0.5f
                    pulse.bass = 0.2f + 0.35f * s * s
                    pulse.mid = 0.18f + 0.25f * ((sin(pulse.timeSec * 5.2f + 1.1f) + 1f) * 0.5f)
                    pulse.treble = 0.12f + 0.2f * ((cos(pulse.timeSec * 6.5f) + 1f) * 0.5f)
                    pulse.level = (pulse.bass + pulse.mid) * 0.5f
                    for (i in pulse.bands.indices) {
                        pulse.bands[i] = (0.15f + 0.55f * ((sin(pulse.timeSec * 4.5f + i * 0.45f) + 1f) * 0.5f)).coerceIn(0f, 1f)
                    }
                } else {
                    pulse.bass *= 0.9f
                    pulse.mid *= 0.9f
                    pulse.treble *= 0.9f
                    pulse.level *= 0.9f
                    for (i in pulse.bands.indices) pulse.bands[i] *= 0.88f
                }
                pulse.tick = now
            }
        }
    }

    val ctx = MochyRenderContext(
        entry = entry,
        song = song,
        isPlaying = isPlaying,
        positionMs = position.positionMs,
        durationMs = durationMs,
        likeStatus = likeStatus,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        hasNext = hasNext,
        hasPrevious = hasPrevious,
        volume = volume,
        lyrics = lyrics,
        queue = queue,
        currentQueueIndex = currentQueueIndex,
        values = values,
        fontFamily = fontFamily,
        accent = accentColor,
        coverTint = accentColor,
        pulse = pulse,
        preview = preview,
        onPlayPause = onPlayPause,
        onNext = onNext,
        onPrevious = onPrevious,
        onSeek = onSeek,
        onVolumeChange = onVolumeChange,
        onToggleLike = onToggleLike,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onOpenMenu = onOpenMenu,
        onOpenCustomise = onOpenCustomise,
        onDismiss = onDismiss,
        onPlayQueueIndex = onPlayQueueIndex,
        isDownloaded = isDownloaded,
        onDownload = onDownload,
        onShare = onShare,
        onOpenLyricsSheet = { showLyricsSheet = true },
        onOpenQueueSheet = { showQueueSheet = true },
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum,
        onOpenEqualizer = onOpenEqualizer,
        onOpenSleepTimer = onOpenSleepTimer,
    )

    val player = entry.player

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // 1. Stacked backgrounds (1..4 layers)
        player.backgrounds.forEach { bg ->
            MochyBackgroundLayer(bg = bg, ctx = ctx)
        }
        if (player.dim > 0.005f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = player.dim)),
            )
        }

        // Responsive scaling (`designWidth` / `scale`)
        val rawDensity = LocalDensity.current
        val minDimDp = min(maxWidth.value, maxHeight.value)
        val designScale = player.designWidth?.let { (minDimDp / it).coerceIn(0.6f, 1.8f) } ?: 1f
        val settingScale = player.scaleSetting?.let { values[it]?.toFloatOrNull()?.coerceIn(0.5f, 2f) } ?: player.scale
        val totalScale = (designScale * settingScale).coerceIn(0.55f, 1.85f)

        val hAlign = when (player.align) {
            MochyAlign.START -> Alignment.Start
            MochyAlign.END -> Alignment.End
            MochyAlign.CENTER -> Alignment.CenterHorizontally
        }

        CompositionLocalProvider(
            LocalDensity provides Density(rawDensity.density * totalScale, rawDensity.fontScale),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = player.paddingDp.dp, vertical = 10.dp),
                horizontalAlignment = hAlign,
            ) {
                // Top handle & header bar
                if (player.handle) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f)),
                    )
                }

                if (player.header.isNotEmpty() || player.menuButtonSide != MochyMenuSide.HIDDEN) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (player.menuButtonSide == MochyMenuSide.START) {
                            MochyTopMenuGlyph(onOpenMenu = ctx.onOpenMenu, preview = preview)
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            player.header.forEach { block ->
                                MochyBlockInRow(block = block, ctx = ctx)
                            }
                        }
                        if (player.menuButtonSide == MochyMenuSide.END) {
                            MochyTopMenuGlyph(onOpenMenu = ctx.onOpenMenu, preview = preview)
                        }
                    }
                }

                val bodyModifier = if (player.scroll) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                }

                Column(
                    modifier = bodyModifier,
                    horizontalAlignment = hAlign,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    player.blocks.forEach { block ->
                        MochyBlockInColumn(block = block, ctx = ctx)
                    }
                }
            }
        }

        if (showLyricsSheet && !preview) {
            io.github.neoruaa.glasmio.ui.GlasmioBottomSheet(
                onDismissRequest = { showLyricsSheet = false },
                fitContent = true,
                alwaysGlass = true,
                title = "Lyrics",
            ) {
                val lines = lyrics.orEmpty()
                val activeIdx = lines.indexOfLast { it.timeMs <= position.positionMs }.coerceAtLeast(0)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Lyrics",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (lines.isEmpty()) {
                        Text(
                            text = "No lyrics available",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 15.sp,
                        )
                    } else {
                        lines.forEachIndexed { idx, line ->
                            val isCur = idx == activeIdx
                            Text(
                                text = line.text,
                                color = if (isCur) Color.White else Color.White.copy(alpha = 0.55f),
                                fontSize = if (isCur) 20.sp else 17.sp,
                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = line.timeMs >= 0L) {
                                        onSeek(line.timeMs)
                                    }
                                    .padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showQueueSheet && !preview) {
            io.github.neoruaa.glasmio.ui.GlasmioBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                fitContent = true,
                alwaysGlass = true,
                title = "Queue",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Up Next",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val upcoming = queue.drop((currentQueueIndex + 1).coerceAtLeast(0))
                    if (upcoming.isEmpty()) {
                        Text(
                            text = "Queue is empty",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 15.sp,
                        )
                    } else {
                        upcoming.take(30).forEachIndexed { offset, qSong ->
                            val targetIdx = currentQueueIndex + 1 + offset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onPlayQueueIndex(targetIdx)
                                        showQueueSheet = false
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = qSong.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = qSong.title,
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = qSong.artist,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MochyTopMenuGlyph(onOpenMenu: () -> Unit, preview: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(enabled = !preview, onClick = onOpenMenu),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = "More",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun MochyBackgroundLayer(bg: MochySkinBackground, ctx: MochyRenderContext) {
    val alphaMod = if (bg.opacity < 0.999f) Modifier.graphicsLayer { alpha = bg.opacity } else Modifier
    when (bg.type.lowercase()) {
        "solid" -> Box(Modifier.fillMaxSize().then(alphaMod).background(Color(0xFF0A0A0D)))
        "color" -> Box(
            Modifier
                .fillMaxSize()
                .then(alphaMod)
                .background(ctx.resolveColor(bg.color, Color(0xFF0D0D12))),
        )
        "gradient" -> {
            val cols = bg.colors.map { ctx.resolveColor(it) }.ifEmpty {
                listOf(ctx.accent.copy(alpha = 0.72f), Color(0xFF0B0B10))
            }
            val safeCols = if (cols.size == 1) listOf(cols[0], Color(0xFF0A0A0D)) else cols
            Box(
                Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .background(Brush.verticalGradient(safeCols)),
            )
        }
        "darkgradient" -> {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ctx.accent.copy(alpha = 0.42f),
                                Color(0xFF101016),
                                Color(0xFF060609),
                            ),
                        ),
                    ),
            )
        }
        "tones" -> {
            val split = ctx.progress.coerceIn(0.05f, 0.95f)
            Box(
                Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .background(
                        Brush.verticalGradient(
                            0f to ctx.accent.copy(alpha = 0.58f),
                            split to ctx.accent.copy(alpha = 0.34f),
                            1f to Color(0xFF0A0A0E),
                        ),
                    ),
            )
        }
        "image" -> {
            val model = ctx.resolveImageModel(bg.image) ?: ctx.song.thumbnailUrl
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .then(if (bg.blurDp > 0.5f) Modifier.blur(bg.blurDp.dp, BlurredEdgeTreatment.Unbounded) else Modifier),
            )
            if (bg.dim > 0.005f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = bg.dim)))
            }
        }
        "shader" -> {
            val src = MochyThemeRegistry.shaderSourceFor(ctx.entry.manifest, bg.shader)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && src != null && !ctx.preview) {
                MochyAgslSurface(
                    source = src,
                    uniforms = bg.uniforms,
                    ctx = ctx,
                    modifier = Modifier.fillMaxSize().then(alphaMod),
                )
            } else {
                MochyBackgroundLayer(
                    bg = bg.fallback ?: MochySkinBackground(type = "ambient"),
                    ctx = ctx,
                )
            }
        }
        "blurredcover", "cover", "coverblur", "livecover" -> {
            AsyncImage(
                model = ctx.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .blur(bg.blurDp.coerceAtLeast(16f).dp, BlurredEdgeTreatment.Unbounded),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = bg.dim.coerceAtLeast(0.32f))),
            )
        }
        else -> {
            // "ambient" default: vibrant artwork-blurred mesh with deep contrast scrim
            AsyncImage(
                model = ctx.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(alphaMod)
                    .blur(48.dp, BlurredEdgeTreatment.Unbounded),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.52f),
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun MochyAgslSurface(
    source: String,
    uniforms: Map<String, Float>,
    ctx: MochyRenderContext,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val compiled = remember(source) {
        runCatching {
            val shader = RuntimeShader(source)
            val declared = DECLARED_UNIFORM.findAll(source).map { it.groupValues[1] }.toSet()
            Triple(shader, ShaderBrush(shader), declared)
        }.getOrNull()
    } ?: return

    val (shader, brush, declared) = compiled
    val density = LocalDensity.current.density
    Spacer(
        modifier = modifier.drawBehind {
            if (ctx.pulse.tick < 0L) return@drawBehind
            if ("size" in declared) shader.setFloatUniform("size", size.width, size.height)
            if ("iResolution" in declared) shader.setFloatUniform("iResolution", size.width, size.height)
            if ("time" in declared) shader.setFloatUniform("time", ctx.pulse.timeSec)
            if ("iTime" in declared) shader.setFloatUniform("iTime", ctx.pulse.timeSec)
            if ("progress" in declared) shader.setFloatUniform("progress", ctx.progress)
            if ("level" in declared) shader.setFloatUniform("level", ctx.pulse.level)
            if ("bass" in declared) shader.setFloatUniform("bass", ctx.pulse.bass)
            if ("mid" in declared) shader.setFloatUniform("mid", ctx.pulse.mid)
            if ("treble" in declared) shader.setFloatUniform("treble", ctx.pulse.treble)
            if ("playing" in declared) shader.setFloatUniform("playing", if (ctx.isPlaying) 1f else 0f)
            if ("density" in declared) shader.setFloatUniform("density", density)
            if ("accent" in declared) shader.setFloatUniform("accent", ctx.accent.red, ctx.accent.green, ctx.accent.blue, ctx.accent.alpha)
            if ("cover" in declared) shader.setFloatUniform("cover", ctx.coverTint.red, ctx.coverTint.green, ctx.coverTint.blue, ctx.coverTint.alpha)
            uniforms.forEach { (k, v) ->
                if (k in declared) runCatching { shader.setFloatUniform(k, v) }
            }
            drawRect(brush = brush)
        },
    )
}

@Composable
private fun Modifier.applyMochyBlockStyle(style: MochyBlockStyle, ctx: MochyRenderContext): Modifier {
    val pausedFactor by animateFloatAsState(
        targetValue = if (ctx.isPlaying) 0f else 1f,
        animationSpec = tween(240),
        label = "mochyPausedState",
    )
    var enterProgress by remember(ctx.song.videoId, style.enter) {
        mutableFloatStateOf(if (style.enter != null && !ctx.preview) 0f else 1f)
    }
    LaunchedEffect(ctx.song.videoId, style.enter) {
        val ent = style.enter ?: return@LaunchedEffect
        if (ctx.preview) return@LaunchedEffect
        if (ent.delayMs > 0) kotlinx.coroutines.delay(ent.delayMs.toLong())
        enterProgress = 1f
    }
    val animEnter by animateFloatAsState(
        targetValue = enterProgress,
        animationSpec = tween(style.enter?.durationMs ?: 300),
        label = "mochyEnter",
    )

    val blurAmount = style.blurDp + ((style.pausedBlurDp ?: style.blurDp) - style.blurDp) * pausedFactor
    val blurMod = if (blurAmount > 0.4f) Modifier.blur(blurAmount.dp, BlurredEdgeTreatment.Unbounded) else Modifier

    return this
        .then(blurMod)
        .graphicsLayer {
            val t = ctx.pulse.timeSec
            val bass = ctx.pulse.bass
            val level = ctx.pulse.level
            var tx = style.xDp.dp.toPx()
            var ty = style.yDp.dp.toPx()
            var rot = style.rotateDeg
            var sc = style.scale
            var al = style.opacity

            style.pausedScale?.let { ps -> sc *= (1f + (ps - 1f) * pausedFactor) }
            style.pausedAlpha?.let { pa -> al *= (1f + (pa - 1f) * pausedFactor) }

            style.enter?.let { ent ->
                val inv = 1f - animEnter
                al *= animEnter
                when (ent.type) {
                    "rise" -> ty += 24.dp.toPx() * inv
                    "drop" -> ty -= 24.dp.toPx() * inv
                    "zoom" -> sc *= (0.86f + 0.14f * animEnter)
                    "slidestart" -> tx -= 32.dp.toPx() * inv
                    "slideend" -> tx += 32.dp.toPx() * inv
                }
            }

            if (!ctx.preview && style.motions.isNotEmpty()) {
                // Read pulse.tick so layer redraws smoothly on frame tick without recomposing
                if (ctx.pulse.tick >= 0L) {
                    for (m in style.motions) {
                        val sp = m.speed
                        val amt = m.amount
                        when (m.type) {
                            "float" -> ty += sin(t * 1.8f * sp) * 6.dp.toPx() * amt
                            "sway" -> rot += sin(t * 1.4f * sp) * 4f * amt
                            "breathe" -> sc *= (1f + sin(t * 1.6f * sp) * 0.04f * amt)
                            "pulse" -> sc *= (1f + level * 0.10f * amt)
                            "beat" -> sc *= (1f + bass * 0.14f * amt)
                            "spin" -> if (ctx.isPlaying) rot += (t * 28f * sp) % 360f
                            "drift" -> tx += sin(t * 1.1f * sp) * 8.dp.toPx() * amt
                            "zoom" -> sc *= (1f + sin(t * 1.2f * sp) * 0.07f * amt)
                            "shake" -> tx += sin(t * 18f * sp) * bass * 5.dp.toPx() * amt
                        }
                    }
                }
            }

            translationX = tx
            translationY = ty
            rotationZ = rot
            scaleX = sc
            scaleY = sc
            alpha = al.coerceIn(0f, 1f)
        }
}

@Composable
private fun ColumnScope.MochyBlockInColumn(block: MochySkinBlock, ctx: MochyRenderContext) {
    if (!ctx.evaluateCondition(block.style.condition)) return
    val baseMod = if (block.style.grow) Modifier.weight(1f) else Modifier
    MochyBlock(block = block, ctx = ctx, modifier = baseMod.applyMochyBlockStyle(block.style, ctx))
}

@Composable
private fun RowScope.MochyBlockInRow(block: MochySkinBlock, ctx: MochyRenderContext) {
    if (!ctx.evaluateCondition(block.style.condition)) return
    val baseMod = if (block.style.grow) Modifier.weight(1f) else Modifier
    MochyBlock(block = block, ctx = ctx, modifier = baseMod.applyMochyBlockStyle(block.style, ctx))
}

@Composable
private fun MochyBlock(
    block: MochySkinBlock,
    ctx: MochyRenderContext,
    modifier: Modifier = Modifier,
) {
    when (block) {
        is MochySkinBlock.Cover -> MochyCoverBlock(block, ctx, modifier)
        is MochySkinBlock.SongField -> {
            val raw = when (block.field) {
                "title" -> ctx.song.title
                "artist" -> ctx.song.artist
                else -> ctx.song.albumName.orEmpty()
            }
            val defaultSize = if (block.field == "title") 22f else 15f
            val defaultWeight = if (block.field == "title") FontWeight.Bold else FontWeight.Medium
            val defaultColor = if (block.field == "title") Color.White else Color.White.copy(alpha = 0.72f)
            MochyTextLine(raw, block.text, defaultSize, defaultWeight, defaultColor, ctx, modifier)
        }
        is MochySkinBlock.Label -> {
            MochyTextLine(ctx.expandTemplate(block.template), block.text, 14f, FontWeight.Medium, Color.White.copy(alpha = 0.85f), ctx, modifier)
        }
        is MochySkinBlock.Time -> {
            val txt = when (block.show) {
                "remaining" -> "-${formatMs((ctx.durationMs - ctx.positionMs).coerceAtLeast(0L))}"
                "length", "duration" -> formatMs(ctx.durationMs)
                else -> formatMs(ctx.positionMs)
            }
            MochyTextLine(txt, block.text, 12f, FontWeight.Medium, Color.White.copy(alpha = 0.72f), ctx, modifier)
        }
        is MochySkinBlock.Picture -> {
            val model = ctx.resolveImageModel(block.image) ?: ctx.resolveImageModel(block.fallback)
            val tint = block.tint?.let { ColorFilter.tint(ctx.resolveColor(it)) }
            val sizeMod = modifier
                .then(if (block.widthDp != null) Modifier.width(block.widthDp.dp) else Modifier)
                .then(if (block.heightDp != null) Modifier.height(block.heightDp.dp) else Modifier)
                .clip(RoundedCornerShape(block.cornerDp.dp))
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = if (block.fitContain) ContentScale.Fit else ContentScale.Crop,
                colorFilter = tint,
                modifier = sizeMod,
            )
        }
        is MochySkinBlock.Progress -> MochyProgressBlock(block, ctx, modifier)
        is MochySkinBlock.Volume -> MochyVolumeBlock(block, ctx, modifier)
        is MochySkinBlock.Controls -> MochyControlsBlock(block, ctx, modifier)
        is MochySkinBlock.Button -> MochyButtonBlock(block, ctx, modifier)
        is MochySkinBlock.Lyrics -> MochyLyricsBlock(block, ctx, modifier)
        is MochySkinBlock.Visualizer -> MochyVisualizerBlock(block, ctx, modifier)
        is MochySkinBlock.Space -> Spacer(modifier.size(block.sizeDp.dp))
        is MochySkinBlock.RowBlock -> {
            val hArr = when (block.align) {
                MochyAlign.START -> Arrangement.spacedBy(block.gapDp.dp, Alignment.Start)
                MochyAlign.END -> Arrangement.spacedBy(block.gapDp.dp, Alignment.End)
                MochyAlign.CENTER -> Arrangement.spacedBy(block.gapDp.dp, Alignment.CenterHorizontally)
            }
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = hArr,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                block.blocks.forEach { child -> MochyBlockInRow(child, ctx) }
            }
        }
        is MochySkinBlock.ColumnBlock -> {
            val hAlign = when (block.align) {
                MochyAlign.START -> Alignment.Start
                MochyAlign.END -> Alignment.End
                MochyAlign.CENTER -> Alignment.CenterHorizontally
            }
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(block.gapDp.dp),
                horizontalAlignment = hAlign,
            ) {
                block.blocks.forEach { child -> MochyBlockInColumn(child, ctx) }
            }
        }
        is MochySkinBlock.StackBlock -> {
            val align = when (block.align) {
                "top" -> Alignment.TopCenter
                "bottom" -> Alignment.BottomCenter
                "start", "left" -> Alignment.CenterStart
                "end", "right" -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (block.heightDp != null) Modifier.height(block.heightDp.dp) else Modifier),
                contentAlignment = align,
            ) {
                block.blocks.forEach { child ->
                    if (ctx.evaluateCondition(child.style.condition)) {
                        MochyBlock(child, ctx, Modifier.applyMochyBlockStyle(child.style, ctx))
                    }
                }
            }
        }
        is MochySkinBlock.PanelBox -> MochyPanelBoxBlock(block, ctx, modifier)
        is MochySkinBlock.BlurBand -> {
            val cols = block.colors.map { ctx.resolveColor(it) }.ifEmpty { listOf(Color.White.copy(alpha = 0.14f)) }
            val shape = RoundedCornerShape(block.cornerDp.dp)
            Box(
                modifier = modifier
                    .then(if (block.widthDp != null) Modifier.width(block.widthDp.dp) else Modifier.fillMaxWidth())
                    .height(block.heightDp.dp)
                    .clip(shape)
                    .then(
                        if (cols.size >= 2) Modifier.background(Brush.verticalGradient(cols))
                        else Modifier.background(cols.first()),
                    ),
            )
        }
        is MochySkinBlock.ShapeBlock -> {
            val shape = when (block.shape) {
                "circle" -> CircleShape
                "pill" -> CircleShape
                else -> RoundedCornerShape(block.cornerDp.dp)
            }
            val fillCol = ctx.resolveColor(block.color, Color.White.copy(alpha = 0.25f))
            val gradCols = block.colors.map { ctx.resolveColor(it) }
            Box(
                modifier = modifier
                    .then(if (block.widthDp != null) Modifier.width(block.widthDp.dp) else Modifier.fillMaxWidth())
                    .height(block.heightDp.dp)
                    .clip(shape)
                    .then(
                        when {
                            block.strokeDp > 0f -> Modifier.border(block.strokeDp.dp, fillCol, shape)
                            gradCols.size >= 2 -> Modifier.background(Brush.horizontalGradient(gradCols))
                            else -> Modifier.background(fillCol)
                        },
                    ),
            )
        }
        is MochySkinBlock.VectorPath -> {
            val fillCol = ctx.resolveColor(block.fill, Color.White)
            val strokeCol = ctx.resolveColor(block.strokeColor, fillCol)
            val path = remember(block.pathData) {
                runCatching { PathParser().parsePathString(block.pathData).toPath() }.getOrNull()
            }
            Canvas(modifier = modifier.size(block.widthDp.dp, block.heightDp.dp)) {
                val p = path ?: return@Canvas
                val sx = size.width / block.viewBoxW.coerceAtLeast(1f)
                val sy = size.height / block.viewBoxH.coerceAtLeast(1f)
                drawContext.canvas.save()
                drawContext.canvas.scale(sx, sy)
                if (block.strokeDp > 0f) {
                    drawPath(p, color = strokeCol, style = Stroke(width = block.strokeDp))
                } else {
                    drawPath(p, color = fillCol)
                }
                drawContext.canvas.restore()
            }
        }
        is MochySkinBlock.ShaderBlock -> {
            val src = MochyThemeRegistry.shaderSourceFor(ctx.entry.manifest, block.shader)
            val shape = RoundedCornerShape(block.cornerDp.dp)
            val boxMod = modifier
                .then(if (block.widthDp != null) Modifier.width(block.widthDp.dp) else Modifier.fillMaxWidth())
                .height(block.heightDp.dp)
                .clip(shape)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && src != null && !ctx.preview) {
                MochyAgslSurface(source = src, uniforms = block.uniforms, ctx = ctx, modifier = boxMod)
            } else {
                Box(boxMod.background(ctx.resolveColor(block.fallback, Color.White.copy(alpha = 0.1f))))
            }
        }
        is MochySkinBlock.BottomBar -> MochyBottomBarBlock(block, ctx, modifier)
        is MochySkinBlock.QueueList -> MochyQueueListBlock(block, ctx, modifier)
        is MochySkinBlock.ScrollBlock -> {
            val hMod = if (block.heightDp != null) Modifier.height(block.heightDp.dp) else Modifier
            if (block.horizontal) {
                Row(
                    modifier = modifier.then(hMod).fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(block.gapDp.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    block.blocks.forEach { child -> MochyBlockInRow(child, ctx) }
                }
            } else {
                Column(
                    modifier = modifier.then(hMod).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(block.gapDp.dp),
                ) {
                    block.blocks.forEach { child -> MochyBlockInColumn(child, ctx) }
                }
            }
        }
    }
}

@Composable
private fun MochyCoverBlock(block: MochySkinBlock.Cover, ctx: MochyRenderContext, modifier: Modifier) {
    val shape = when (block.shape) {
        "circle" -> CircleShape
        "square" -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(block.cornerDp.dp)
    }
    val sizeMod = when {
        block.widthDp != null && block.heightDp != null -> Modifier.size(block.widthDp.dp, block.heightDp.dp)
        block.widthDp != null -> Modifier.width(block.widthDp.dp).aspectRatio(block.aspect)
        block.heightDp != null -> Modifier.height(block.heightDp.dp).aspectRatio(block.aspect)
        else -> Modifier.fillMaxWidth(block.sizeFraction).aspectRatio(block.aspect)
    }
    Box(
        modifier = modifier
            .then(sizeMod)
            .graphicsLayer {
                if (block.spin && ctx.isPlaying && !ctx.preview) {
                    if (ctx.pulse.tick >= 0L) {
                        rotationZ = (ctx.pulse.timeSec * 24f * block.spinSpeed) % 360f
                    }
                }
            }
            .then(if (block.shadow) Modifier.shadow(16.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ctx.song.thumbnailUrl,
            contentDescription = ctx.song.title,
            contentScale = if (block.fitContain) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (block.bleed) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.32f)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
                        ),
                    ),
            )
        }
        val frameModel = ctx.resolveImageModel(block.frame)
        if (frameModel != null) {
            AsyncImage(
                model = frameModel,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MochyTextLine(
    raw: String,
    text: MochySkinText,
    defaultSize: Float,
    defaultWeight: FontWeight,
    defaultColor: Color,
    ctx: MochyRenderContext,
    modifier: Modifier,
) {
    val content = if (text.upper) raw.uppercase(Locale.getDefault()) else raw
    val widthMod = if (text.wrap) modifier else modifier.fillMaxWidth()
    Text(
        text = content,
        color = ctx.resolveColor(text.color, defaultColor),
        fontSize = (text.sizeSp ?: defaultSize).sp,
        fontWeight = text.weight ?: defaultWeight,
        fontFamily = ctx.fontFamily,
        letterSpacing = if (text.letterSpacingEm != 0f) text.letterSpacingEm.em else 0.sp,
        textAlign = text.align ?: TextAlign.Start,
        maxLines = text.lines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFamily = ctx.fontFamily),
        modifier = widthMod,
    )
}

@Composable
private fun MochyProgressBlock(block: MochySkinBlock.Progress, ctx: MochyRenderContext, modifier: Modifier) {
    val activeCol = ctx.resolveColor(block.color, Color.White)
    val trackCol = ctx.resolveColor(block.track, Color.White.copy(alpha = 0.24f))
    val barH = when (block.barStyle) {
        "thick" -> 10.dp
        "pill" -> 14.dp
        "thin" -> 3.dp
        else -> 5.dp
    }
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val shownFrac = dragFrac ?: ctx.progress

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .then(
                    if (block.seek && !ctx.preview && ctx.durationMs > 0L) {
                        Modifier
                            .pointerInput(ctx.durationMs) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    ctx.onSeek((frac * ctx.durationMs).toLong())
                                }
                            }
                            .pointerInput(ctx.durationMs) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        dragFrac?.let { f -> ctx.onSeek((f * ctx.durationMs).toLong()) }
                                        dragFrac = null
                                    },
                                    onDragCancel = { dragFrac = null },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        dragFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    },
                                )
                            }
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(barH)) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackCol, cornerRadius = r)
                val fillW = (size.width * shownFrac).coerceAtLeast(size.height)
                drawRoundRect(color = activeCol, size = Size(fillW.coerceAtMost(size.width), size.height), cornerRadius = r)
            }
        }
        if (block.times) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatMs(if (dragFrac != null) (dragFrac!! * ctx.durationMs).toLong() else ctx.positionMs),
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 11.5.sp,
                    fontFamily = ctx.fontFamily,
                )
                Text(
                    text = "-${formatMs((ctx.durationMs - (if (dragFrac != null) (dragFrac!! * ctx.durationMs).toLong() else ctx.positionMs)).coerceAtLeast(0L))}",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 11.5.sp,
                    fontFamily = ctx.fontFamily,
                )
            }
        }
    }
}

@Composable
private fun MochyVolumeBlock(block: MochySkinBlock.Volume, ctx: MochyRenderContext, modifier: Modifier) {
    val activeCol = ctx.resolveColor(block.color, Color.White)
    val trackCol = ctx.resolveColor(block.track, Color.White.copy(alpha = 0.24f))
    val barH = when (block.barStyle) {
        "thick" -> 9.dp
        "pill" -> 12.dp
        "thin" -> 3.dp
        else -> 5.dp
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (block.icons) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .then(
                    if (!ctx.preview) {
                        Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    ctx.onVolumeChange((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    ctx.onVolumeChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(barH)) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackCol, cornerRadius = r)
                val fillW = (size.width * ctx.volume.coerceIn(0f, 1f)).coerceAtLeast(size.height)
                drawRoundRect(color = activeCol, size = Size(fillW.coerceAtMost(size.width), size.height), cornerRadius = r)
            }
        }
        if (block.icons) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MochyControlsBlock(block: MochySkinBlock.Controls, ctx: MochyRenderContext, modifier: Modifier) {
    val haptics = rememberHaptics()
    val playSize = block.sizeDp.dp
    val sideSize = (block.sizeDp * 0.72f).dp
    val fillCol = ctx.resolveColor(block.fill, Color.White)
    val iconCol = ctx.resolveColor(block.icon, if (block.plain) Color.White else Color.Black)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(sideSize)
                .clip(CircleShape)
                .clickable(enabled = !ctx.preview) {
                    haptics.play(Haptic.Tap)
                    ctx.onPrevious()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(sideSize * 0.78f),
            )
        }
        Box(
            modifier = Modifier
                .size(playSize)
                .clip(CircleShape)
                .then(if (block.plain) Modifier else Modifier.background(fillCol))
                .clickable(enabled = !ctx.preview) {
                    haptics.play(Haptic.Tap)
                    ctx.onPlayPause()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (ctx.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (ctx.isPlaying) "Pause" else "Play",
                tint = iconCol,
                modifier = Modifier.size(playSize * 0.58f),
            )
        }
        Box(
            modifier = Modifier
                .size(sideSize)
                .clip(CircleShape)
                .clickable(enabled = !ctx.preview) {
                    haptics.play(Haptic.Tap)
                    ctx.onNext()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(sideSize * 0.78f),
            )
        }
    }
}

@Composable
private fun MochyButtonBlock(block: MochySkinBlock.Button, ctx: MochyRenderContext, modifier: Modifier) {
    val haptics = rememberHaptics()
    val isActive = when (block.action.lowercase()) {
        "like", "favorite", "star" -> ctx.likeStatus == LikeStatus.LIKE
        "shuffle" -> ctx.shuffleEnabled
        "repeat" -> ctx.repeatMode != Player.REPEAT_MODE_OFF
        "download" -> ctx.isDownloaded
        "toggle" -> block.toggleKey?.let { ctx.values[it].equals("true", ignoreCase = true) } == true
        else -> false
    }
    val tint = ctx.resolveColor(
        block.color,
        if (isActive) ctx.accent else Color.White,
    )
    val fill = block.fill?.let { ctx.resolveColor(it) } ?: Color.White.copy(alpha = if (isActive) 0.22f else 0.12f)
    val imgPath = if (isActive && !block.imageOn.isNullOrBlank()) block.imageOn else block.image
    val imgModel = ctx.resolveImageModel(imgPath)

    Box(
        modifier = modifier
            .size(block.sizeDp.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable(enabled = !ctx.preview) {
                haptics.play(Haptic.Tap)
                ctx.runAction(block.action, block.toggleKey, block.setKey, block.setValue)
            },
        contentAlignment = Alignment.Center,
    ) {
        if (imgModel != null) {
            AsyncImage(
                model = imgModel,
                contentDescription = block.action,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((block.sizeDp * 0.56f).dp),
            )
        } else {
            Icon(
                imageVector = iconForMochyAction(block.action, ctx),
                contentDescription = block.action,
                tint = tint,
                modifier = Modifier.size((block.sizeDp * 0.54f).dp),
            )
        }
    }
}

private fun iconForMochyAction(action: String, ctx: MochyRenderContext): ImageVector = when (action.lowercase()) {
    "playpause" -> if (ctx.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    "play" -> Icons.Rounded.PlayArrow
    "pause" -> Icons.Rounded.Pause
    "prev", "previous" -> Icons.Rounded.SkipPrevious
    "next" -> Icons.Rounded.SkipNext
    "like", "favorite", "star" -> if (ctx.likeStatus == LikeStatus.LIKE) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
    "shuffle" -> Icons.Rounded.Shuffle
    "repeat" -> if (ctx.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
    "lyrics" -> Icons.Rounded.Lyrics
    "queue" -> Icons.AutoMirrored.Rounded.QueueMusic
    "forward", "forward10" -> Icons.Rounded.Forward10
    "forward30" -> Icons.Rounded.Forward30
    "rewind", "back10" -> Icons.Rounded.Replay10
    "rewind30" -> Icons.Rounded.Replay30
    "restart" -> Icons.Rounded.Replay
    "customise", "customize", "equalizer" -> Icons.Rounded.Tune
    "download" -> if (ctx.isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download
    "share" -> Icons.Rounded.Share
    "close", "dismiss" -> Icons.Rounded.Close
    "volumeup" -> Icons.AutoMirrored.Rounded.VolumeUp
    "volumedown" -> Icons.AutoMirrored.Rounded.VolumeDown
    "mute" -> Icons.AutoMirrored.Rounded.VolumeOff
    "visualizer" -> Icons.Rounded.GraphicEq
    else -> Icons.Rounded.MoreHoriz
}

@Composable
private fun MochyLyricsBlock(block: MochySkinBlock.Lyrics, ctx: MochyRenderContext, modifier: Modifier) {
    val lines = ctx.lyrics.orEmpty()
    val baseColor = ctx.resolveColor(block.color, Color.White.copy(alpha = 0.45f))
    val activeCol = ctx.resolveColor(block.activeColor, Color.White)
    val activeIdx = remember(lines, ctx.positionMs) {
        lines.indexOfLast { it.timeMs <= ctx.positionMs }.coerceAtLeast(0)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(block.heightDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (lines.isEmpty()) {
            Text(
                text = "No lyrics",
                color = baseColor,
                fontSize = 14.sp,
                fontFamily = ctx.fontFamily,
            )
        } else {
            val start = (activeIdx - 1).coerceAtLeast(0)
            val end = (activeIdx + 2).coerceAtMost(lines.lastIndex)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(block.gapDp.dp),
                horizontalAlignment = when (block.align) {
                    TextAlign.Start -> Alignment.Start
                    TextAlign.End -> Alignment.End
                    else -> Alignment.CenterHorizontally
                },
            ) {
                for (i in start..end) {
                    val line = lines[i]
                    val isCur = i == activeIdx
                    Text(
                        text = line.text,
                        color = if (isCur) activeCol else baseColor,
                        fontSize = (if (isCur) block.sizeSp else block.sizeSp * 0.84f).sp,
                        fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = ctx.fontFamily,
                        textAlign = block.align ?: TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .then(
                                if (!isCur && block.blurDp > 0.3f) {
                                    Modifier.blur(block.blurDp.dp, BlurredEdgeTreatment.Unbounded)
                                } else Modifier,
                            )
                            .clickable(enabled = block.seek && !ctx.preview && line.timeMs >= 0L) {
                                ctx.onSeek(line.timeMs)
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun MochyVisualizerBlock(block: MochySkinBlock.Visualizer, ctx: MochyRenderContext, modifier: Modifier) {
    val barColor = ctx.resolveColor(block.color, ctx.accent)
    val count = block.count.coerceIn(4, 40)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(block.heightDp.dp),
    ) {
        if (ctx.pulse.tick < 0L) return@Canvas
        val bands = ctx.pulse.bands
        val w = size.width
        val h = size.height
        val cap = if (block.round) StrokeCap.Round else StrokeCap.Butt

        when (block.vizStyle) {
            "wave" -> {
                val path = Path()
                for (i in 0 until count) {
                    val frac = i / (count - 1).coerceAtLeast(1).toFloat()
                    val bIdx = (frac * (bands.size - 1)).roundToInt().coerceIn(0, bands.lastIndex)
                    val amp = (0.08f + bands[bIdx] * 0.88f).coerceIn(0.05f, 1f)
                    val x = frac * w
                    val y = h * 0.5f + sin(i * 0.8f + ctx.pulse.timeSec * 5f) * (h * 0.42f * amp)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = barColor, style = Stroke(width = 3.dp.toPx(), cap = cap))
            }
            "ring" -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val baseR = min(w, h) * 0.28f
                val maxBar = min(w, h) * 0.20f
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (2f * PI.toFloat())
                    val bIdx = (i * bands.size / count).coerceIn(0, bands.lastIndex)
                    val len = (4.dp.toPx() + bands[bIdx] * maxBar).coerceAtLeast(2f)
                    val x0 = cx + cos(angle) * baseR
                    val y0 = cy + sin(angle) * baseR
                    val x1 = cx + cos(angle) * (baseR + len)
                    val y1 = cy + sin(angle) * (baseR + len)
                    drawLine(barColor, Offset(x0, y0), Offset(x1, y1), strokeWidth = 3.dp.toPx(), cap = cap)
                }
            }
            "dots" -> {
                val step = w / count
                for (i in 0 until count) {
                    val bIdx = (i * bands.size / count).coerceIn(0, bands.lastIndex)
                    val v = bands[bIdx].coerceIn(0.08f, 1f)
                    val cx = step * (i + 0.5f)
                    val cy = h - v * h * 0.82f - 4.dp.toPx()
                    val r = (step * block.fill * 0.45f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                    drawCircle(barColor.copy(alpha = 0.35f + 0.65f * v), radius = r, center = Offset(cx, cy))
                }
            }
            "mirror" -> {
                val step = w / count
                val barW = (step * block.fill).coerceAtLeast(2.dp.toPx())
                val corner = if (block.round) CornerRadius(barW / 2f, barW / 2f) else CornerRadius.Zero
                for (i in 0 until count) {
                    val bIdx = (i * bands.size / count).coerceIn(0, bands.lastIndex)
                    val bh = (h * (0.12f + bands[bIdx] * 0.84f)).coerceIn(barW, h)
                    val x = step * i + (step - barW) * 0.5f
                    drawRoundRect(barColor, Offset(x, (h - bh) * 0.5f), Size(barW, bh), corner)
                }
            }
            else -> {
                // "bars"
                val step = w / count
                val barW = (step * block.fill).coerceAtLeast(2.dp.toPx())
                val corner = if (block.round) CornerRadius(barW / 2f, barW / 2f) else CornerRadius.Zero
                for (i in 0 until count) {
                    val bIdx = (i * bands.size / count).coerceIn(0, bands.lastIndex)
                    val bh = (h * (0.10f + bands[bIdx] * 0.88f)).coerceIn(barW, h)
                    val x = step * i + (step - barW) * 0.5f
                    drawRoundRect(barColor, Offset(x, h - bh), Size(barW, bh), corner)
                }
            }
        }
    }
}

@Composable
private fun MochyPanelBoxBlock(block: MochySkinBlock.PanelBox, ctx: MochyRenderContext, modifier: Modifier) {
    val shape = RoundedCornerShape(block.cornerDp.dp)
    val gradCols = block.colors.map { ctx.resolveColor(it) }
    val fillCol = if (block.glass) {
        ctx.resolveColor(block.fill, Color.White.copy(alpha = 0.14f))
    } else {
        ctx.resolveColor(block.fill, Color.White.copy(alpha = 0.08f))
    }
    val strokeCol = ctx.resolveColor(
        block.strokeColor,
        Color.White.copy(alpha = if (block.glass) 0.24f else 0.16f),
    )
    val strokeW = if (block.strokeDp > 0f) block.strokeDp.dp else if (block.glass) 0.85.dp else 0.dp
    val interactive = (!block.action.isNullOrBlank() || !block.toggleKey.isNullOrBlank()) && !ctx.preview

    val boxMod = modifier
        .then(if (block.widthDp != null) Modifier.width(block.widthDp.dp) else Modifier.fillMaxWidth())
        .then(if (block.heightDp != null) Modifier.height(block.heightDp.dp) else Modifier)
        .clip(shape)
        .then(
            if (gradCols.size >= 2) {
                val brush = when (block.gradient) {
                    "horizontal" -> Brush.horizontalGradient(gradCols)
                    "diagonal" -> Brush.linearGradient(gradCols)
                    else -> Brush.verticalGradient(gradCols)
                }
                Modifier.background(brush)
            } else {
                Modifier.background(fillCol)
            },
        )
        .then(if (strokeW > 0.dp) Modifier.border(strokeW, strokeCol, shape) else Modifier)
        .then(
            if (interactive) {
                Modifier.clickable { ctx.runAction(block.action ?: "toggle", toggleKey = block.toggleKey) }
            } else Modifier,
        )
        .padding(block.paddingDp.dp)

    if (block.horizontal) {
        Row(
            modifier = boxMod,
            horizontalArrangement = Arrangement.spacedBy(block.gapDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            block.blocks.forEach { child -> MochyBlockInRow(child, ctx) }
        }
    } else {
        Column(
            modifier = boxMod,
            verticalArrangement = Arrangement.spacedBy(block.gapDp.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            block.blocks.forEach { child -> MochyBlockInColumn(child, ctx) }
        }
    }
}

@Composable
private fun MochyBottomBarBlock(block: MochySkinBlock.BottomBar, ctx: MochyRenderContext, modifier: Modifier) {
    if (block.barStyle == "volume") {
        MochyVolumeBlock(MochySkinBlock.Volume(color = block.color), ctx, modifier)
        return
    }
    val pillFill = ctx.resolveColor(block.fill, Color.White.copy(alpha = 0.14f))
    val iconCol = ctx.resolveColor(block.color, Color.White)
    val shape = RoundedCornerShape(block.cornerDp.dp)

    if (block.barStyle == "cards") {
        val nextSong = ctx.queue.getOrNull(ctx.currentQueueIndex + 1)
        val curLine = ctx.lyrics.orEmpty().lastOrNull { it.timeMs <= ctx.positionMs }?.text
            ?: "Lyrics"
        Row(
            modifier = modifier.fillMaxWidth().height(block.heightDp.coerceAtLeast(56f).dp),
            horizontalArrangement = Arrangement.spacedBy(block.gapDp.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(pillFill)
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
                    .clickable(enabled = !ctx.preview) { ctx.runAction("lyrics") }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text("LYRICS", color = iconCol.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(curLine, color = iconCol, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(pillFill)
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
                    .clickable(enabled = !ctx.preview) { ctx.runAction("queue") }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text("UP NEXT", color = iconCol.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(nextSong?.title ?: "Queue", color = iconCol, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth().height(block.heightDp.dp),
        horizontalArrangement = Arrangement.spacedBy(block.gapDp.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val actions = listOf("lyrics", "like", "queue", "more")
        actions.forEach { act ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(pillFill)
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
                    .clickable(enabled = !ctx.preview) { ctx.runAction(act) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconForMochyAction(act, ctx),
                    contentDescription = act,
                    tint = iconCol,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MochyQueueListBlock(block: MochySkinBlock.QueueList, ctx: MochyRenderContext, modifier: Modifier) {
    val upcoming = remember(ctx.queue, ctx.currentQueueIndex, block.limit) {
        val start = (ctx.currentQueueIndex + 1).coerceAtLeast(0)
        if (start >= ctx.queue.size) emptyList()
        else ctx.queue.subList(start, min(ctx.queue.size, start + block.limit))
            .mapIndexed { idx, s -> (start + idx) to s }
    }
    val titleCol = ctx.resolveColor(block.text.color, Color.White)
    val artistCol = ctx.resolveColor(block.artistColor, Color.White.copy(alpha = 0.65f))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(block.heightDp.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(block.gapDp.dp),
    ) {
        upcoming.forEachIndexed { rowIdx, (queueIdx, item) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !ctx.preview) { ctx.onPlayQueueIndex(queueIdx) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (block.showNumbers) {
                    Text(
                        text = "${rowIdx + 1}",
                        color = artistCol,
                        fontSize = 12.sp,
                        fontFamily = ctx.fontFamily,
                        modifier = Modifier.width(18.dp),
                    )
                }
                if (block.covers) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(block.coverSizeDp.dp)
                            .clip(RoundedCornerShape(block.cornerDp.dp)),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = titleCol,
                        fontSize = (block.text.sizeSp ?: 13.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = ctx.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.artist,
                        color = artistCol,
                        fontSize = 11.5.sp,
                        fontFamily = ctx.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${s.toString().padStart(2, '0')}"
}
