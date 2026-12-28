package com.music.storm.ui.screens

import com.music.storm.ui.icons.SfIcons
import com.music.storm.wear.WatchInstaller
import android.content.Context
import androidx.annotation.StringRes
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Surface
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WebAssetOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import com.music.storm.data.lyrics.translationLanguageName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.kyant.shapes.Capsule
import com.music.storm.data.settings.PosterBackgroundStyle
import com.music.storm.ui.components.HoldToConfirmRow
import com.music.storm.ui.components.HoldToConfirmSheet
import com.music.storm.ui.components.IosSwitch
import com.music.storm.ui.player.poster.PosterMiniPreview
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.music.storm.AppIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.music.storm.ui.components.isGlassSupported
import com.music.storm.ui.components.languageDisplayNameRes
import com.music.storm.ui.components.MessageState
import com.music.storm.ui.components.SearchField
import com.music.storm.ui.components.thumbnailBorder
import com.music.storm.ui.performance.resolvePerformanceRefreshRate
import com.music.storm.ui.performance.supportedPerformanceRefreshRates
import com.music.storm.data.model.Account
import com.music.storm.data.LocalMediaRepository
import com.music.storm.data.NerdStats
import com.music.storm.data.scrobbling.LastFM
import com.music.storm.data.listentogether.ListenTogether
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.data.settings.OutputPcmMode
import com.music.storm.data.settings.BitPerfectMode
import com.music.storm.playback.AudioDecoders
import com.music.storm.playback.AudioOutputStatus
import com.music.storm.playback.audio.bitperfect.BitPerfectOutput
import com.music.storm.ui.components.DecoderFormatHeader
import com.music.storm.ui.components.ReorderableDecoderList
import com.music.storm.data.settings.AutomixPerformanceMode
import com.music.storm.playback.smart.AutomixModels
import com.music.storm.R
import com.music.storm.data.sources.DeviceCodecs
import com.music.storm.data.settings.AudioQuality
import com.music.storm.data.settings.DownloadQuality
import com.music.storm.data.settings.ThemeMode
import com.music.storm.data.settings.AppFont
import com.music.storm.data.settings.PlayerTheme
import com.music.storm.data.model.Song
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
import com.music.storm.data.stats.Backup
import com.music.storm.playback.AudioCache
import com.music.storm.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.Locale

/**
 * Grouped settings, in the shape phones have taught people to expect: inset
 * cards of rows, a leading glyph per row, the current value on the right, and a
 * plain-language footer under any group whose effect isn't obvious from its
 * title. Anything with more than two choices opens a sheet rather than pushing
 * a row of chips into the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** The window's width, for the gates that depend on it. */
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onEqualizer: () -> Unit,
    onOpenReplay: () -> Unit,
    /** Opens [DriveBackupScreen], under Backup and Restore. */
    onDriveBackup: () -> Unit,
    onLyricsSources: () -> Unit,
    onTranslationLanguage: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onWearOs: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    onAppLanguage: () -> Unit,
    onEditSignatureApi: () -> Unit,
    onCustomizeHome: () -> Unit = {},
    onEditProxy: () -> Unit = {},
    /**
     * Asks before [mode] is turned on: it hands volume to the DAC at full
     * scale. Shown in the app's frosted alert, which needs the app's blur.
     */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    /** Asks before a DAC with no settable volume may play at full scale. */
    onConfirmFixedVolume: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /** Currently playing track, shown live inside the Appearance preview card. */
    currentSong: Song? = null,
    /** Opens the full-screen Software Update screen when an update is available. */
    onOpenUpdateScreen: () -> Unit = {},
    /**
     * The category this page is, or null for the main page — which lists the
     * categories rather than their rows, until something is typed into its
     * search field.
     */
    section: SettingsCategory? = null,
    /** Opens one category as a page of its own. */
    onOpenSection: (SettingsCategory) -> Unit = {},
    /** Opens a choice with more options than its row can show, as a page. */
    onOpenChoice: (SettingsChoiceKind) -> Unit = {},
    /** Opens the Advanced Liquid Glass tuning & live preview page. */
    onOpenAdvancedLiquidGlass: () -> Unit = {},
    /** Opens the Storm Font marketplace & custom font picker. */
    onOpenStormFonts: () -> Unit = {},
) {
    val context = LocalContext.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val automixModels by AutomixModels.state.collectAsStateWithLifecycle()
    val karaokeModelState by AutomixModels.karaokeState.collectAsStateWithLifecycle()
    val roformerModelState by AutomixModels.roformerState.collectAsStateWithLifecycle()
    val karaokeFeature by AppSettings.karaokeFeature.collectAsStateWithLifecycle()
    val karaokeUnsupported by com.music.storm.playback.karaoke.KaraokeDevice.unsupported.collectAsStateWithLifecycle()
    val bypassKaraokeDeviceSupport by AppSettings.bypassKaraokeDeviceSupport.collectAsStateWithLifecycle()
    val karaokeMultiThread by AppSettings.karaokeMultiThreadEnabled.collectAsStateWithLifecycle()
    val karaokeThreads by AppSettings.karaokeThreads.collectAsStateWithLifecycle()
    val karaokeCpuPriority by AppSettings.karaokeCpuPriority.collectAsStateWithLifecycle()
    val karaokeAheadWindows by AppSettings.karaokeAheadWindows.collectAsStateWithLifecycle()
    val karaokeLowMemory by AppSettings.karaokeLowMemoryMode.collectAsStateWithLifecycle()
    val karaokeEngineMode by AppSettings.karaokeEngineMode.collectAsStateWithLifecycle()
    val fakeLossless by AppSettings.fakeLosslessEnabled.collectAsStateWithLifecycle()
    val lyricsShaderEnabled by AppSettings.lyricsShaderEnabled.collectAsStateWithLifecycle()
    val playerBeatParticlesEnabled by AppSettings.playerBeatParticlesEnabled.collectAsStateWithLifecycle()
    val playerBeatParticlesSensitivity by AppSettings.playerBeatParticlesSensitivity.collectAsStateWithLifecycle()
    val playerBeatParticlesIntensity by AppSettings.playerBeatParticlesIntensity.collectAsStateWithLifecycle()
    val playerBeatParticlesAmount by AppSettings.playerBeatParticlesAmount.collectAsStateWithLifecycle()
    val playerBeatParticlesSize by AppSettings.playerBeatParticlesSize.collectAsStateWithLifecycle()
    val playerBeatParticlesSpeed by AppSettings.playerBeatParticlesSpeed.collectAsStateWithLifecycle()
    val playerBeatParticlesGlow by AppSettings.playerBeatParticlesGlowEnabled.collectAsStateWithLifecycle()
    var showBeatParticlesSheet by remember { mutableStateOf(false) }
    var showMochyThemesSheet by remember { mutableStateOf(false) }
    val hapticFeedback by AppSettings.hapticFeedbackEnabled.collectAsStateWithLifecycle()
    val autoPlayOnBluetooth by AppSettings.autoPlayOnBluetoothConnection.collectAsStateWithLifecycle()
    val homeSpeedDial by AppSettings.homeSpeedDial.collectAsStateWithLifecycle()
    val hideHomeChips by AppSettings.hideHomeChips.collectAsStateWithLifecycle()
    val disableArtistVideo by AppSettings.disableArtistVideo.collectAsStateWithLifecycle()
    val portraitCoverArt by AppSettings.portraitCoverArt.collectAsStateWithLifecycle()
    val keepScreenOn by AppSettings.keepScreenOn.collectAsStateWithLifecycle()
    val proxyEnabled by AppSettings.proxyEnabled.collectAsStateWithLifecycle()
    val proxyProtocol by AppSettings.proxyProtocol.collectAsStateWithLifecycle()
    val proxyHost by AppSettings.proxyHost.collectAsStateWithLifecycle()
    val proxyPort by AppSettings.proxyPort.collectAsStateWithLifecycle()
    val dnsProvider by AppSettings.dnsProvider.collectAsStateWithLifecycle()
    val lockScreenPlayer by AppSettings.lockScreenPlayer.collectAsStateWithLifecycle()
    val lockScreenWhenPaused by AppSettings.lockScreenWhenPaused.collectAsStateWithLifecycle()
    val lockScreenLargeClock by AppSettings.lockScreenLargeClock.collectAsStateWithLifecycle()
    val lockScreenAnimatedArtwork by AppSettings.lockScreenAnimatedArtwork.collectAsStateWithLifecycle()
    val lockScreenTallArtwork by AppSettings.lockScreenTallArtwork.collectAsStateWithLifecycle()
    val lockScreenQuickActions by AppSettings.lockScreenQuickActions.collectAsStateWithLifecycle()
    val lockScreenKeepAwake by AppSettings.lockScreenKeepAwake.collectAsStateWithLifecycle()
    val automixPerformance by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
    val skipSilence by AppSettings.skipSilence.collectAsStateWithLifecycle()
    val sleepTimerFadeOut by AppSettings.sleepTimerFadeOut.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    val directSourceStream by AppSettings.directSourceStream.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val nerdStats by AppSettings.showNerdStats.collectAsStateWithLifecycle()
    val bestPart by AppSettings.showBestPart.collectAsStateWithLifecycle()
    val listenTogetherButton by AppSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassMode by AppSettings.liquidGlassMode.collectAsStateWithLifecycle()
    val glassDiffusion by AppSettings.glassDiffusion.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val autoCheckUpdates by AppSettings.autoCheckUpdates.collectAsStateWithLifecycle()
    val preferUniversalUpdate by AppSettings.preferUniversalUpdate.collectAsStateWithLifecycle()
    val availableUpdate by com.music.storm.data.AppUpdateChecker.available.collectAsStateWithLifecycle()
    var checkingForUpdates by remember { mutableStateOf(false) }
    var updateCheckStatus by remember { mutableStateOf<String?>(null) }
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val animatedCanvas by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val signatureApiEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureApiUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val fullBleedDetailArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val showTotalDuration by AppSettings.showTotalDuration.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    val posterVisualizer by AppSettings.posterVisualizer.collectAsStateWithLifecycle()
    val posterVisualizerScale by AppSettings.posterVisualizerScale.collectAsStateWithLifecycle()
    val posterBackground by AppSettings.posterBackground.collectAsStateWithLifecycle()
    val posterSeekArc by AppSettings.posterSeekArc.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val hideLyricsPreview by AppSettings.hideLyricsPreview.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val flacDecoderOrder by AppSettings.flacDecoderOrder.collectAsStateWithLifecycle()
    val flacDecodersEnabled by AppSettings.flacDecodersEnabled.collectAsStateWithLifecycle()
    val aacDecoderOrder by AppSettings.aacDecoderOrder.collectAsStateWithLifecycle()
    val aacDecodersEnabled by AppSettings.aacDecodersEnabled.collectAsStateWithLifecycle()
    val opusDecoderOrder by AppSettings.opusDecoderOrder.collectAsStateWithLifecycle()
    val opusDecodersEnabled by AppSettings.opusDecodersEnabled.collectAsStateWithLifecycle()
    val mp3DecoderOrder by AppSettings.mp3DecoderOrder.collectAsStateWithLifecycle()
    val mp3DecodersEnabled by AppSettings.mp3DecodersEnabled.collectAsStateWithLifecycle()
    val vorbisDecoderOrder by AppSettings.vorbisDecoderOrder.collectAsStateWithLifecycle()
    val vorbisDecodersEnabled by AppSettings.vorbisDecodersEnabled.collectAsStateWithLifecycle()
    val showFpsCounter by AppSettings.showFpsCounter.collectAsStateWithLifecycle()
    val bypassSourcesOutput by AppSettings.bypassSourcesOutputRestriction.collectAsStateWithLifecycle()
    val bypassStreamingOnly by AppSettings.bypassStreamingOnlyRestriction.collectAsStateWithLifecycle()
    val customAudioDecodersEnabled by AppSettings.customAudioDecodersEnabled.collectAsStateWithLifecycle()
    val stormDiscordDismissedAt by AppSettings.stormDiscordBannerDismissedAt.collectAsStateWithLifecycle()
    var stormDiscordBannerHidden by remember(stormDiscordDismissedAt) {
        mutableStateOf(AppSettings.isStormDiscordBannerDismissedNow(stormDiscordDismissedAt))
    }
    LaunchedEffect(stormDiscordDismissedAt) {
        if (stormDiscordDismissedAt <= 0L) {
            stormDiscordBannerHidden = false
            return@LaunchedEffect
        }
        val remaining = AppSettings.STORM_DISCORD_BANNER_COOLDOWN_MS -
            (System.currentTimeMillis() - stormDiscordDismissedAt)
        if (remaining <= 0L) {
            stormDiscordBannerHidden = false
        } else {
            stormDiscordBannerHidden = true
            kotlinx.coroutines.delay(remaining)
            stormDiscordBannerHidden = false
        }
    }
    var showChangelogDialog by remember { mutableStateOf(false) }
    val translationLanguage by AppSettings.translationLanguage.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val sessionId by AppSettings.audioSessionId.collectAsStateWithLifecycle()
    val outputPcmMode by AppSettings.outputPcmMode.collectAsStateWithLifecycle()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsStateWithLifecycle()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
    val bitPerfectStatus by BitPerfectOutput.status.collectAsStateWithLifecycle()
    val bitPerfectReady by BitPerfectOutput.ready.collectAsStateWithLifecycle()
    val dacVolume by BitPerfectOutput.hardwareVolume.collectAsStateWithLifecycle()
    val usbAllowFixedVolume by AppSettings.usbAllowFixedVolume.collectAsStateWithLifecycle()
    val convertForLimitedDac by AppSettings.convertForLimitedDac.collectAsStateWithLifecycle()
    val loudnessNormalization by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by AppSettings.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val outputStatus by AudioOutputStatus.current.collectAsStateWithLifecycle()
    val playingFormat by NerdStats.current.collectAsStateWithLifecycle()
    val playingDolbyAtmos = playingFormat?.isDolbyAtmos == true
    val cacheLimitBytes by AppSettings.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val exportDownloads by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val syncDownloadedPlaylists by AppSettings.syncDownloadedPlaylists.collectAsStateWithLifecycle()
    val downloadLikedSongs by AppSettings.downloadLikedSongs.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by AppSettings.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val hideStatusBarInPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val hideSongStatus by AppSettings.hideSongStatus.collectAsStateWithLifecycle()
    val showQueueHistory by AppSettings.showQueueHistory.collectAsStateWithLifecycle()
    val swipeToPlayNext by AppSettings.swipeToPlayNext.collectAsStateWithLifecycle()
    val dontRepeatSuggestions by AppSettings.dontRepeatSuggestions.collectAsStateWithLifecycle()
    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
    val squareVideoThumbnails by AppSettings.squareVideoThumbnails.collectAsStateWithLifecycle()
    val hideRecents by AppSettings.hideRecents.collectAsStateWithLifecycle()
    val hideHomeVideos by AppSettings.hideHomeVideos.collectAsStateWithLifecycle()
    val hideTopPicks by AppSettings.hideTopPicks.collectAsStateWithLifecycle()
    val hideHomeMoods by AppSettings.hideHomeMoods.collectAsStateWithLifecycle()
    val smartVersionAlignment by AppSettings.smartVersionAlignment.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    // Scrobbling states
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsStateWithLifecycle()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by AppSettings.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val lastfmNowPlayingEnabled by AppSettings.lastfmNowPlaying.collectAsStateWithLifecycle()
    val scrobbleMinDuration by AppSettings.scrobbleMinDuration.collectAsStateWithLifecycle()
    val scrobbleDelayPercent by AppSettings.scrobbleDelayPercent.collectAsStateWithLifecycle()
    val scrobbleDelaySeconds by AppSettings.scrobbleDelaySeconds.collectAsStateWithLifecycle()
    val listenBrainzEnabled by AppSettings.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    val replayGenres by AppSettings.replayGenres.collectAsStateWithLifecycle()

    // Read here so the row can say "In a party · ABC123" rather than making
    // somebody open the screen to find out whether they are still in one.
    val party by ListenTogether.state.collectAsStateWithLifecycle()

    // Filters the rows below — see [SettingsSearch]. Blank shows everything,
    // exactly as if the field weren't there.
    // Saveable so a search survives a trip into one of the pages it found.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // What the last export or import did, shown on the row that did it rather
    // than as a toast: a backup is the one action here whose outcome nobody can
    // check by looking at the app afterwards. Held per direction, or an import's
    // result reports itself under the word "Export".
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var confirmClearSongCache by remember { mutableStateOf(false) }
    var confirmClearImageCache by remember { mutableStateOf(false) }
    var confirmClearLyricsCache by remember { mutableStateOf(false) }
    var showCachedLyricsDialog by remember { mutableStateOf(false) }
    var showDnsSheet by remember { mutableStateOf(false) }
    val cachedLyricsEntries by com.music.storm.data.lyrics.LyricsDiskCache.entries.collectAsStateWithLifecycle()
    val cachedLyricsBytes by com.music.storm.data.lyrics.LyricsDiskCache.totalBytes.collectAsStateWithLifecycle()
    var confirmDeleteAutomixModel by remember { mutableStateOf(false) }
    var confirmDeleteKaraokeModel by remember { mutableStateOf(false) }
    var confirmDeleteRoformerModel by remember { mutableStateOf(false) }
    var showPerformanceWarning by remember { mutableStateOf(false) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()

    val batterySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        showPerformanceConfirmation = true
    }
    val localMusicFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { folder ->
        if (folder == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        AppSettings.setLocalMusicFolderUri(folder.toString())
    }

    /**
     * Both halves go through the system document picker rather than a path of
     * this app's own choosing. That is what puts the file somewhere the user can
     * actually find it — Drive, Files, a folder they already back up — and it
     * means neither direction needs a storage permission, since the grant
     * arrives with the document they picked.
     */
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            exportStatus = Backup.exportTo(context, target).fold(
                onSuccess = { months ->
                    context.getString(R.string.export_succeeded, context.countOfMonths(months))
                },
                onFailure = {
                    context.getString(R.string.export_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            importStatus = Backup.importFrom(context, source).fold(
                onSuccess = {
                    if (it.migratedFromBitChord) {
                        "Migrated ${context.countOfMonths(it.months)} & ${it.settings} settings from BitChord"
                    } else {
                        context.getString(R.string.import_succeeded, context.countOfMonths(it.months), it.from)
                    }
                },
                onFailure = {
                    context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    var activeMigrationDialog by remember { mutableStateOf<Backup.MigrationSource?>(null) }
    var bitChordMigrationStatus by remember { mutableStateOf<String?>(null) }
    var reChordMigrationStatus by remember { mutableStateOf<String?>(null) }
    var pendingMigrationSource by remember { mutableStateOf<Backup.MigrationSource?>(null) }
    var pendingMigrationUri by remember { mutableStateOf<Uri?>(null) }
    var pendingMigrationPreview by remember { mutableStateOf<Backup.Preview?>(null) }
    var migrationIncludeListening by remember { mutableStateOf(true) }
    var migrationIncludeSettings by remember { mutableStateOf(true) }
    var migrationImporting by remember { mutableStateOf(false) }

    val migrationImportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        val expected = pendingMigrationSource ?: return@rememberLauncherForActivityResult
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            Backup.inspectFrom(context, source, expected = expected).fold(
                onSuccess = { preview ->
                    pendingMigrationUri = source
                    pendingMigrationPreview = preview
                    migrationIncludeListening = preview.months > 0
                    migrationIncludeSettings = preview.settingsCount > 0
                },
                onFailure = { err ->
                    val msg = context.getString(R.string.import_failed, err.message ?: context.getString(R.string.unknown_error))
                    if (expected == Backup.MigrationSource.RECHORD) reChordMigrationStatus = msg else bitChordMigrationStatus = msg
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                },
            )
        }
    }
    var showListenBrainzTokenDialog by remember { mutableStateOf(false) }
    val scrobbleScope = rememberCoroutineScope()

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?.replace('-', ' ')
        }.getOrNull() ?: "0.05 Beta"
    }

    // Made fresh on every pass rather than remembered: it tallies the rows
    // that answered to the query, and that tally has to start from zero each
    // time the query changes.
    //
    // A category page shows all of its rows, so it searches for nothing. The
    // main page searches every category at once: typed into, it lays out the
    // rows that answer from all of them, as the single page Settings once was.
    val searching = section == null && searchQuery.isNotBlank()
    // Render Settings groups progressively one by one across animation frames instead of
    // composing every group, slider, and live preview synchronously on frame 0.
    var revealedGroups by remember(section) { androidx.compose.runtime.mutableIntStateOf(1) }
    LaunchedEffect(section, searching) {
        if (searching) {
            revealedGroups = Int.MAX_VALUE
        } else {
            revealedGroups = 1
            while (revealedGroups < 24) {
                androidx.compose.runtime.withFrameNanos { }
                revealedGroups++
            }
        }
    }
    val search = SettingsSearch(
        query = if (section == null) searchQuery else "",
        inPage = section != null,
        maxVisibleGroups = if (searching) Int.MAX_VALUE else revealedGroups,
    )
    fun shows(category: SettingsCategory) = section == category || searching
    val watchAvailable = remember { WatchInstaller.available(context) }

    // What is left after a keystroke is a different list, and the offset the
    // last one was scrolled to means nothing in it.
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    var isFirstSearchComposition by remember { mutableStateOf(true) }
    LaunchedEffect(searchQuery) {
        if (isFirstSearchComposition) {
            // Skip the initial composition — on Activity recreation, and on
            // coming back from a page opened here: rememberSaveable already
            // restored the scroll position and the query it belongs to.
            isFirstSearchComposition = false
        } else {
            isFirstSearchComposition = false
            scrollState.scrollTo(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(contentPadding),
    ) {
        SettingsPageTitle(stringResource(section?.title ?: R.string.settings))
        if (section == null) {
            AnimatedVisibility(
                visible = searchQuery.isBlank() && !stormDiscordBannerHidden,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                    expandFrom = Alignment.Top,
                ) + fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                ),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 340f),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(tween(180)) + scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = tween(220),
                ),
            ) {
                StormDiscordCard(
                    onJoin = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/6PyEWuxvX")),
                            )
                        }
                    },
                    onDismiss = { AppSettings.setStormDiscordBannerDismissed(true) },
                )
            }
            if (searchQuery.isBlank() && !stormDiscordBannerHidden) {
                Spacer(Modifier.height(8.dp))
            }
        }
        if (section == null) {
            SearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSubmit = {},
                placeholder = stringResource(R.string.settings_search_hint),
                modifier = Modifier
                    .padding(start = 20.dp, end = 20.dp, bottom = 4.dp)
                    .clip(ContinuousRoundedRectangle(22.dp)),
            )

            SearchableSettingsGroup(search) {
                val accountTitle = stringResource(R.string.account_integrations)
                // What the row opens is the scrobbling screen, so the services it
                // signs into are worth typing at this field even though none of
                // them is named on the row itself.
                row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                    val avatarUrl = account?.thumbnailUrl?.takeIf { signedIn }
                    SettingsRow(
                        icon = SfIcons.Person,
                        iconContent = avatarUrl?.let { url ->
                            {
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(ICON_SIZE).clip(CircleShape),
                                )
                            }
                        },
                        title = accountTitle,
                        subtitle = account?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                        onClick = onAccountScrobbling,
                    )
                }
            }

            // The row that used to sit at the top of this group was called
            // "Lossless / HQ Audio" and toggled `SourceRegistry.setModuleEnabled` —
            // it switched the *module source* on and off, not lossless. Sources
            // above lists that as the module's own row now. Lossless itself is no
            // longer a setting at all — see
            // [SourceResolver.requestForNow][com.music.storm.data.sources.SourceResolver.requestForNow].
            SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
                val sourceTitle = stringResource(R.string.source)
                val sourceSubtitle = stringResource(R.string.sources_subtitle)
                row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                    SettingsRow(
                        icon = SfIcons.Extension,
                        title = sourceTitle,
                        subtitle = sourceSubtitle,
                        onClick = onSources,
                    )
                }
                // One line on purpose: it qualifies the row above rather than
                // being a setting of its own, so it reads as part of Sources.
                val directSourceTitle = stringResource(R.string.direct_source_stream)
                // Drawn like the animated-cover cellular line: no icon, no divider.
                row(directSourceTitle, "addon", "direct", "prefetch", "read-ahead", divided = false) {
                    // Off for the length of a party: holding every fetch until a
                    // track is about to play would leave this phone behind the
                    // others at each sync — see [DirectSourceGate.isActive].
                    SettingsSubRow(
                        title = directSourceTitle,
                        checked = directSourceStream && !party.inParty,
                        onCheckedChange = AppSettings::setDirectSourceStream,
                        subtitle = stringResource(R.string.direct_source_stream_in_party).takeIf { party.inParty },
                        enabled = !party.inParty,
                    )
                }
                val onWifiTitle = stringResource(R.string.on_wifi)
                row(onWifiTitle, "wi-fi", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.Wifi,
                        title = onWifiTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == false },
                        value = wifiQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_WIFI) },
                    )
                }
                val onMobileDataTitle = stringResource(R.string.on_mobile_data)
                row(onMobileDataTitle, "cellular", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.SignalCellularAlt,
                        title = onMobileDataTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == true },
                        value = cellularQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_CELLULAR) },
                    )
                }
                // Sits with the quality ceilings rather than with Playback: it
                // decides which version of a track gets fetched, the same question
                // the two rows above answer, and not how one is played back.
                //
                // Greyed rather than hidden where the device can't decode E-AC-3.
                // A missing row reads as a feature the app doesn't have; a disabled
                // one with a reason under it is the difference between "Storm
                // has no Atmos" and "this phone has no Dolby decoder", and only the
                // second is true. The stored preference is left untouched either
                // way — see [AppSettings.dolbyAtmos].
                val dolbyAtmosTitle = stringResource(R.string.dolby_atmos)
                row(dolbyAtmosTitle, "surround", "e-ac-3") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SettingsRow(
                            iconPainter = painterResource(R.drawable.ic_dolby_atmos),
                            title = dolbyAtmosTitle,
                            subtitle = stringResource(
                                if (dolbyAtmosSupported) {
                                    R.string.dolby_atmos_subtitle
                                } else {
                                    R.string.dolby_atmos_unavailable
                                },
                            ),
                            enabled = dolbyAtmosSupported,
                            trailing = {
                                IosSwitch(
                                    checked = dolbyAtmos && dolbyAtmosSupported,
                                    onCheckedChange = AppSettings::setDolbyAtmos,
                                    enabled = dolbyAtmosSupported,
                                )
                            },
                            onClick = { AppSettings.setDolbyAtmos(!dolbyAtmos) },
                        )
                    }
                }
            }

            // The categories, each a page of its own — until there is a query,
            // when their rows answer here instead (below).
            if (!searching) {
                SettingsCategoryList(onOpen = onOpenSection)
            }
        }

        // Its own group rather than rows bolted onto the two above, because a
        // download is not a third kind of connection. The ceilings answer "what
        // does this minute cost"; these answer "what am I keeping, and when may
        // it be fetched" — and those two questions only make sense read
        // together, which is what puts them side by side here.
        if (shows(SettingsCategory.DOWNLOADS)) SearchableSettingsGroup(search, header = stringResource(R.string.downloads)) {
            val downloadQualityTitle = stringResource(R.string.download_quality)
            row(downloadQualityTitle, "offline", "lossless") {
                SettingsRow(
                    icon = SfIcons.Download,
                    title = downloadQualityTitle,
                    subtitle = stringResource(R.string.download_quality_subtitle, downloadQuality.perTrack),
                    value = downloadQuality.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.DOWNLOAD_QUALITY) },
                )
            }
            // Reads as part of Download quality above it, not as a setting
            // of its own — same treatment as Play animated cover over
            // cellular gets under Animated cover art.
            val downloadWifiOnlyTitle = stringResource(R.string.download_wifi_only)
            row(downloadWifiOnlyTitle, "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = downloadWifiOnlyTitle,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = stringResource(R.string.blocking).takeIf { wifiOnlyDownloads && metered == true },
                )
            }
            val exportDownloadsTitle = stringResource(R.string.export_compatible_downloads)
            row(exportDownloadsTitle, "music folder") {
                SettingsSubRow(
                    title = exportDownloadsTitle,
                    checked = exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = "Music/Storm".takeIf { exportDownloads },
                )
            }
            val syncPlaylistsTitle = stringResource(R.string.sync_downloaded_playlists)
            row(syncPlaylistsTitle, "playlist", "new songs", "background", "automatic") {
                SettingsSubRow(
                    title = syncPlaylistsTitle,
                    checked = syncDownloadedPlaylists,
                    onCheckedChange = AppSettings::setSyncDownloadedPlaylists,
                    subtitle = stringResource(R.string.sync_downloaded_playlists_subtitle),
                )
            }
            val downloadLikedTitle = stringResource(R.string.download_liked_songs)
            row(downloadLikedTitle, "liked", "favorites", "offline", "automatic") {
                SettingsSubRow(
                    title = downloadLikedTitle,
                    checked = downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                    subtitle = stringResource(R.string.download_liked_songs_subtitle),
                )
            }
        }

        if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.playback),
            footer = stringResource(R.string.bit_perfect_bypassed_footer).takeIf { bitPerfectReady },
        ) {
            val outputPrecisionTitle = stringResource(R.string.output_precision)
            row(outputPrecisionTitle, "pcm", "bit depth", "sample rate", "dac") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = outputPrecisionTitle,
                    subtitle = buildString {
                        append(outputStatus.sink)
                        append(" · ")
                        append(outputStatus.deviceName)
                        (outputStatus.actualSampleRateHz ?: outputStatus.sampleRatesHz.firstOrNull())
                            ?.let { append(" · ${it / 1000.0} kHz") }
                        append(" · ")
                        append(AudioOutputStatus.encodingLabel(outputStatus))
                    },
                )
                SegmentedControl(
                    options = OutputPcmMode.entries.map(OutputPcmMode::label),
                    selectedIndex = OutputPcmMode.entries.indexOf(outputPcmMode),
                    onSelect = { AppSettings.setOutputPcmMode(OutputPcmMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val preferUsbDacTitle = stringResource(R.string.prefer_usb_dac)
            row(preferUsbDacTitle, "headphone", "output") {
                SettingsSubRow(
                    title = preferUsbDacTitle,
                    checked = preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isUsb },
                )
            }
            val bitPerfectTitle = stringResource(R.string.bit_perfect_output)
            row(bitPerfectTitle, "usb", "dac", "exclusive", "hi-res", "bitperfect") {
                // The mode and the device it names can both be long, so they
                // go under the title rather than beside it, where they left
                // the title and status no room.
                SettingsRow(
                    icon = SfIcons.Usb,
                    title = bitPerfectTitle,
                    subtitleContent = {
                        Column {
                            Text(
                                text = bitPerfectSubtitle(bitPerfectMode, bitPerfectStatus),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = bitPerfectMode.localizedLabel(),
                                modifier = Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { onOpenChoice(SettingsChoiceKind.BIT_PERFECT) },
                )
            }
            // The DAC's own attenuator: the only volume direct USB has, since
            // nothing upstream may scale a sample. It and the row after it
            // belong to Bit-perfect output, so neither is divided from it.
            dacVolume?.let { volume ->
                val dacVolumeTitle = stringResource(R.string.dac_volume)
                row(dacVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SliderRow(
                        icon = SfIcons.VolumeUp,
                        title = dacVolumeTitle,
                        subtitle = stringResource(R.string.dac_volume_subtitle),
                        value = "%.1f dB".format(volume.currentDb),
                        sliderValue = volume.currentDb.toFloat(),
                        onSliderValue = { BitPerfectOutput.setHardwareVolume(it.toDouble()) },
                        valueRange = volume.minDb.toFloat()..volume.maxDb.toFloat(),
                        steps = 0,
                    )
                }
            }
            if (bitPerfectMode == BitPerfectMode.USB_DIRECT) {
                val fixedVolumeTitle = stringResource(R.string.usb_allow_fixed_volume)
                row(fixedVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SettingsSubRow(
                        title = fixedVolumeTitle,
                        subtitle = stringResource(R.string.usb_allow_fixed_volume_subtitle),
                        checked = usbAllowFixedVolume,
                        onCheckedChange = { on ->
                            if (on) onConfirmFixedVolume() else AppSettings.setUsbAllowFixedVolume(false)
                        },
                    )
                }
            }
            if (bitPerfectMode != BitPerfectMode.OFF && bitPerfectMode.isSupported) {
                val convertTitle = stringResource(R.string.convert_for_limited_dac)
                row(convertTitle, "convert", "resample", "usb", "dac", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = convertTitle,
                        subtitle = stringResource(R.string.convert_for_limited_dac_subtitle),
                        checked = convertForLimitedDac,
                        onCheckedChange = AppSettings::setConvertForLimitedDac,
                    )
                }
            }
            val loudnessTitle = stringResource(R.string.loudness_normalization)
            row(loudnessTitle, "loudness", "volume", "normalize", "replaygain", "lufs") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.VolumeUp,
                        title = loudnessTitle,
                        subtitle = stringResource(R.string.loudness_normalization_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = loudnessNormalization,
                                onCheckedChange = AppSettings::setLoudnessNormalization,
                            )
                        },
                        onClick = { AppSettings.setLoudnessNormalization(!loudnessNormalization) },
                    )
                }
            }
            val loudnessSpeakerTitle = stringResource(R.string.loudness_off_on_speaker)
            row(loudnessSpeakerTitle, "loudness", "speaker", "normalize") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsSubRow(
                        title = loudnessSpeakerTitle,
                        checked = loudnessOffOnSpeaker,
                        onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                    )
                }
            }
            // Automix decides its own length from each pair of tracks —
            // tempo, key, structure — so it replaces the manual slider rather
            // than needing it set to anything first.
            if (!smartFade) {
                val crossfadeTitle = stringResource(R.string.crossfade)
                row(crossfadeTitle, "fade", "gapless") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SliderRow(
                            icon = SfIcons.Waves,
                            title = crossfadeTitle,
                            subtitle = stringResource(R.string.crossfade_subtitle),
                            value = if (crossfade == 0) stringResource(R.string.off) else "${crossfade}s",
                            sliderValue = crossfade.toFloat(),
                            onSliderValue = { AppSettings.setCrossfadeSeconds(it.roundToInt()) },
                            valueRange = 0f..12f,
                            steps = 11,
                        )
                    }
                }
            }
            val automixTitle = stringResource(R.string.automix)
            val artTransitionTitle = stringResource(R.string.automix_art_transition)
            val miniArtTransitionTitle = stringResource(R.string.automix_mini_art_transition)
            row(
                automixTitle, "crossfade", "smart fade", "mix",
                artTransitionTitle.takeIf { smartFade }, miniArtTransitionTitle.takeIf { smartFade },
            ) {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.AutoAwesome,
                        title = automixTitle,
                        subtitle = stringResource(
                            if (smartFade) R.string.automix_enabled_subtitle else R.string.automix_disabled_subtitle,
                        ),
                        trailing = {
                            IosSwitch(
                                checked = smartFade,
                                onCheckedChange = AppSettings::setSmartFadeEnabled,
                            )
                        },
                        onClick = { AppSettings.setSmartFadeEnabled(!smartFade) },
                    )
                    if (smartFade) {
                        val artwork by AppSettings.autoMixArtwork.collectAsStateWithLifecycle()
                        SettingsSubRow(
                            title = artTransitionTitle,
                            subtitle = stringResource(R.string.automix_art_transition_subtitle),
                            checked = artwork.artTransition,
                            onCheckedChange = AppSettings::setAutoMixArtTransition,
                            enabled = !bitPerfectReady,
                            subtitleEndPadding = 12.dp,
                        )
                        SettingsSubRow(
                            title = miniArtTransitionTitle,
                            subtitle = stringResource(R.string.automix_mini_art_transition_subtitle),
                            checked = artwork.miniPlayerTransition,
                            onCheckedChange = AppSettings::setAutoMixMiniPlayerTransition,
                            enabled = !bitPerfectReady,
                            titleMaxLines = 2,
                            subtitleEndPadding = 12.dp,
                        )
                    }
                }
            }
            // The weights Automix analyses with live outside the APK (see
            // AutomixModels): switching Automix on fetches them by itself,
            // and this row lets them be fetched ahead of time, retried after
            // a failure, or removed to free the space.
            val automixModelTitle = stringResource(R.string.automix_model)
            row(automixModelTitle, "automix", "model", "download", "storage", "free space") {
                val modelMb = (AutomixModels.totalBytes / 1_000_000).toInt()
                when (val model = automixModels) {
                    is AutomixModels.State.Downloading -> ModelDownloadProgressRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        fraction = model.fraction,
                        downloadedBytes = model.downloadedBytes,
                        totalBytes = model.totalBytes.takeIf { it > 0L } ?: AutomixModels.totalBytes,
                    )
                    // The action sits under the description rather than on the
                    // right, where it squeezed the title and the text.
                    AutomixModels.State.Failed -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_models_failed),
                                stringResource(R.string.retry),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                    AutomixModels.State.Ready -> SettingsRow(
                        icon = SfIcons.Downloaded,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_ready, modelMb),
                                stringResource(R.string.delete),
                                actionColor = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = { confirmDeleteAutomixModel = true },
                        trailing = {},
                    )
                    AutomixModels.State.Missing -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_missing),
                                stringResource(R.string.automix_model_download, modelMb),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                }
            }
            val automixPerformanceTitle = stringResource(R.string.automix_performance)
            row(automixPerformanceTitle, "cpu", "battery") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = automixPerformanceTitle,
                        subtitle = stringResource(R.string.automix_performance_subtitle),
                        value = automixPerformance.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUTOMIX_PERFORMANCE) },
                    )
                }
            }
            val skipSilenceTitle = stringResource(R.string.skip_silence)
            row(skipSilenceTitle, "silence") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.VolumeOff,
                        title = skipSilenceTitle,
                        // Silence skipping is Media3's own processor, and
                        // `DefaultAudioSink.configure` appends that processor list
                        // only on its 16-bit branch — the float branch gets the
                        // format converter and nothing else. So on a float track
                        // this switch really does nothing, and the row says so
                        // rather than letting someone toggle it and wonder. The
                        // equaliser is unaffected: it runs upstream of that sink.
                        subtitle = if (outputStatus.actualEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                            stringResource(R.string.skip_silence_float_subtitle)
                        } else {
                            stringResource(R.string.skip_silence_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = skipSilence,
                                onCheckedChange = AppSettings::setSkipSilence,
                            )
                        },
                        onClick = { AppSettings.setSkipSilence(!skipSilence) },
                    )
                }
            }
            val sleepTimerFadeOutTitle = stringResource(R.string.sleep_timer_fade_out)
            row(sleepTimerFadeOutTitle, "sleep", "timer", "fade") {
                SettingsRow(
                    icon = SfIcons.SleepTimer,
                    title = sleepTimerFadeOutTitle,
                    subtitle = stringResource(R.string.sleep_timer_fade_out_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = sleepTimerFadeOut,
                            onCheckedChange = AppSettings::setSleepTimerFadeOut,
                        )
                    },
                    onClick = { AppSettings.setSleepTimerFadeOut(!sleepTimerFadeOut) },
                )
            }
            val spatialAudioTitle = stringResource(R.string.spatial_audio)
            row(spatialAudioTitle, "surround", "3d") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.SurroundSound,
                        title = spatialAudioTitle,
                        // Widening a JOC stream would fight the object-based mix
                        // Dolby has already spatialized, so the service holds this
                        // off for the duration of an Atmos track — see
                        // `PlaybackService.applySpatialAudioEnabled`. Said on the
                        // row because the switch stays where the listener left it,
                        // and a switch reading "on" over an effect that is not
                        // running is the same silent lie the equaliser screen used
                        // to tell.
                        subtitle = if (playingDolbyAtmos) {
                            stringResource(R.string.spatial_audio_atmos_subtitle)
                        } else {
                            stringResource(R.string.spatial_audio_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = spatialAudio,
                                onCheckedChange = AppSettings::setSpatialAudio,
                            )
                        },
                        onClick = { AppSettings.setSpatialAudio(!spatialAudio) },
                    )
                }
            }
            // The system panel is not listed here as well. A device with a
            // Dolby or Dirac panel has something Storm cannot reproduce and
            // keeps its row — but one level in, at the foot of the equaliser
            // screen, rather than as a second equaliser entry alongside ours.
            val equalizerTitle = stringResource(R.string.equalizer)
            row(equalizerTitle, "eq", "bass", "treble") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = equalizerTitle,
                        subtitle = stringResource(R.string.equalizer_subtitle),
                        onClick = onEqualizer,
                    )
                }
            }
            val hapticFeedbackTitle = stringResource(R.string.haptic_feedback)
            row(hapticFeedbackTitle, "haptic", "vibrate", "vibration", "feedback", "touch") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = hapticFeedbackTitle,
                    subtitle = stringResource(R.string.haptic_feedback_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hapticFeedback,
                            onCheckedChange = AppSettings::setHapticFeedbackEnabled,
                        )
                    },
                    onClick = { AppSettings.setHapticFeedbackEnabled(!hapticFeedback) },
                )
            }
            val autoPlayBtTitle = stringResource(R.string.auto_play_on_bluetooth_connection)
            row(autoPlayBtTitle, "bluetooth", "auto", "play", "resume", "headphones") {
                SettingsRow(
                    icon = SfIcons.Bluetooth,
                    title = autoPlayBtTitle,
                    subtitle = stringResource(R.string.auto_play_on_bluetooth_connection_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = autoPlayOnBluetooth,
                            onCheckedChange = AppSettings::setAutoPlayOnBluetoothConnection,
                        )
                    },
                    onClick = { AppSettings.setAutoPlayOnBluetoothConnection(!autoPlayOnBluetooth) },
                )
            }
        }

        // Per-format Audio Decoders (BitChord PR #2308, incl. Rust/Symphonia in-process decoders) under Playback.
        if (shows(SettingsCategory.PLAYBACK)) {
            val decoderSavedOrders = mapOf(
                AudioDecoders.Format.FLAC.key to flacDecoderOrder,
                AudioDecoders.Format.AAC.key to aacDecoderOrder,
                AudioDecoders.Format.OPUS.key to opusDecoderOrder,
                AudioDecoders.Format.MP3.key to mp3DecoderOrder,
                AudioDecoders.Format.VORBIS.key to vorbisDecoderOrder,
            )
            val decoderSavedEnabledSets = mapOf(
                AudioDecoders.Format.FLAC.key to flacDecodersEnabled,
                AudioDecoders.Format.AAC.key to aacDecodersEnabled,
                AudioDecoders.Format.OPUS.key to opusDecodersEnabled,
                AudioDecoders.Format.MP3.key to mp3DecodersEnabled,
                AudioDecoders.Format.VORBIS.key to vorbisDecodersEnabled,
            )
            SearchableSettingsGroup(
                search,
                header = stringResource(R.string.audio_decoders),
                footer = if (!customAudioDecodersEnabled) {
                    "Enable to pick and reorder per-format audio decoders, including Rust Symphonia in-process codecs."
                } else {
                    null
                },
            ) {
                row("New Audio Decoder", "decoder", "codec", "rust", "symphonia", "flac", "aac", "opus", "mp3") {
                    SettingsRow(
                        icon = SfIcons.GraphicEq,
                        title = "New Audio Decoder",
                        subtitle = if (customAudioDecodersEnabled) {
                            "Custom per-format decoder priority active"
                        } else {
                            "Using system default decoder order"
                        },
                        trailing = {
                            IosSwitch(
                                checked = customAudioDecodersEnabled,
                                onCheckedChange = AppSettings::setCustomAudioDecodersEnabled,
                            )
                        },
                        onClick = { AppSettings.setCustomAudioDecodersEnabled(!customAudioDecodersEnabled) },
                    )
                }
            }

            AnimatedVisibility(
                visible = customAudioDecodersEnabled,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 320f),
                ) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    AudioDecoders.Format.entries.forEach { format ->
                        val entries = AudioDecoders.displayEntries(format, decoderSavedOrders.getValue(format.key))
                        if (entries.isEmpty()) return@forEach
                        val enabled = AudioDecoders.displayEnabled(format, decoderSavedEnabledSets.getValue(format.key))
                        SearchableSettingsGroup(search) {
                            val keywords = mutableListOf("decoder", "codec", "rust", "symphonia", format.key)
                            if (format == AudioDecoders.Format.FLAC) keywords += "samsung"
                            row(format.label, *keywords.toTypedArray()) {
                                DecoderFormatHeader(label = format.label)
                                ReorderableDecoderList(
                                    format = format,
                                    entries = entries,
                                    enabled = enabled,
                                    onReorder = { AppSettings.setDecoderOrderFor(format.key, it.map(AudioDecoders.Entry::name)) },
                                    onToggle = { entry ->
                                        val next = if (entry.name in enabled) {
                                            if (enabled.size <= 1) return@ReorderableDecoderList
                                            enabled - entry.name
                                        } else {
                                            enabled + entry.name
                                        }
                                        AppSettings.setDecoderOrderFor(format.key, entries.map { it.name })
                                        AppSettings.setDecodersEnabledFor(format.key, next)
                                    },
                                )
                            }
                            if (format == AudioDecoders.Format.FLAC &&
                                outputPcmMode == OutputPcmMode.FLOAT_32 &&
                                entries.any { it.kind == AudioDecoders.Kind.SAMSUNG && it.name in enabled }
                            ) {
                                row(format.label, "decoder", "samsung", "float", divided = false) {
                                    Text(
                                        text = stringResource(R.string.flac_decoder_samsung_float_warning),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = ROW_INSET, vertical = 9.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    SearchableSettingsGroup(
                        search,
                        footer = stringResource(R.string.flac_decoder_list_order),
                    ) {
                        row(stringResource(R.string.reset_to_default), "decoder", "reset", "default", divided = false) {
                            DestructiveRow(
                                label = stringResource(R.string.reset_to_default),
                                onClick = AppSettings::resetAudioDecoderSettings,
                            )
                        }
                    }
                }
            }
        }

        if (shows(SettingsCategory.KARAOKE)) {
            SearchableSettingsGroup(search, header = "Karaoke") {
                val karaokeTitle = stringResource(R.string.karaoke_setting)
                row(karaokeTitle, "karaoke", "vocals", "stems", "sing", "mic", "instrumental") {
                    val blocked = karaokeUnsupported && !bypassKaraokeDeviceSupport
                    SettingsRow(
                        icon = Icons.Rounded.MicExternalOn,
                        title = karaokeTitle,
                        subtitle = stringResource(
                            if (blocked) R.string.karaoke_setting_unsupported else R.string.karaoke_setting_subtitle,
                        ),
                        enabled = !blocked,
                        trailing = {
                            IosSwitch(
                                checked = karaokeFeature && !blocked,
                                enabled = !blocked,
                                onCheckedChange = { on ->
                                    if (on) KaraokeAlert.asking = true else AppSettings.setKaraokeFeature(false)
                                },
                            )
                        },
                        onClick = if (blocked) null else {
                            {
                                if (!karaokeFeature) KaraokeAlert.asking = true else AppSettings.setKaraokeFeature(false)
                            }
                        },
                    )
                }
                row("Download Karaoke Model", "karaoke", "model", "download", "scnet", "onnx", "stems", "storage") {
                    val karaokeMb = (AutomixModels.karaokeModelBytes / 1_000_000).toInt().coerceAtLeast(1)
                    when (val model = karaokeModelState) {
                        is AutomixModels.State.Downloading -> ModelDownloadProgressRow(
                            icon = SfIcons.Download,
                            title = "Karaoke Stem Model",
                            fraction = model.fraction,
                            downloadedBytes = model.downloadedBytes,
                            totalBytes = model.totalBytes.takeIf { it > 0L } ?: AutomixModels.karaokeModelBytes,
                        )
                        AutomixModels.State.Failed -> SettingsRow(
                            icon = SfIcons.Download,
                            title = "Karaoke Stem Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Download failed ($karaokeMb MB)",
                                    stringResource(R.string.retry),
                                )
                            },
                            onClick = AutomixModels::downloadKaraoke,
                            trailing = {},
                        )
                        AutomixModels.State.Ready -> SettingsRow(
                            icon = SfIcons.Downloaded,
                            title = "Karaoke Stem Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Downloaded ($karaokeMb MB · SCNet 4-stem)",
                                    stringResource(R.string.delete),
                                    actionColor = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = { confirmDeleteKaraokeModel = true },
                            trailing = {},
                        )
                        AutomixModels.State.Missing -> SettingsRow(
                            icon = SfIcons.Download,
                            title = "Karaoke Stem Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Required for real-time vocal & stem separation",
                                    "Download ($karaokeMb MB)",
                                )
                            },
                            onClick = AutomixModels::downloadKaraoke,
                            trailing = {},
                        )
                    }
                }
                row("Karaoke Engine Mode", "karaoke", "storm", "onnx", "roformer", "bs-roformer", "voice", "vocal", "engine") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ROW_INSET, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Vocal Removal Engine",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Storm separates 4 stems fast; ONNX uses BS-RoFormer for ultra-detailed voice-only removal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SegmentedControl(
                            options = listOf("Storm (4-Stem)", "ONNX (BS-RoFormer)"),
                            selectedIndex = karaokeEngineMode.coerceIn(0, 1),
                            onSelect = AppSettings::setKaraokeEngineMode,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                row("Download BS-RoFormer ONNX Model", "karaoke", "roformer", "bs-roformer", "onnx", "download", "model", "voice") {
                    val rfMb = (AutomixModels.roformerModelBytes / 1_000_000).toInt().coerceAtLeast(1)
                    when (val model = roformerModelState) {
                        is AutomixModels.State.Downloading -> ModelDownloadProgressRow(
                            icon = SfIcons.Download,
                            title = "BS-RoFormer ONNX Model",
                            fraction = model.fraction,
                            downloadedBytes = model.downloadedBytes,
                            totalBytes = model.totalBytes.takeIf { it > 0L } ?: AutomixModels.roformerModelBytes,
                        )
                        AutomixModels.State.Failed -> SettingsRow(
                            icon = SfIcons.Download,
                            title = "BS-RoFormer ONNX Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Download failed ($rfMb MB · Voice-Only)",
                                    stringResource(R.string.retry),
                                )
                            },
                            onClick = AutomixModels::downloadRoformer,
                            trailing = {},
                        )
                        AutomixModels.State.Ready -> SettingsRow(
                            icon = SfIcons.Downloaded,
                            title = "BS-RoFormer ONNX Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Downloaded ($rfMb MB · Mel-Band RoFormer MIT)",
                                    stringResource(R.string.delete),
                                    actionColor = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = { confirmDeleteRoformerModel = true },
                            trailing = {},
                        )
                        AutomixModels.State.Missing -> SettingsRow(
                            icon = SfIcons.Download,
                            title = "BS-RoFormer ONNX Model",
                            subtitleContent = {
                                SubtitleWithAction(
                                    "Ultra-detailed voice-only removal (port-bs-roformer-onnx)",
                                    "Download ($rfMb MB)",
                                )
                            },
                            onClick = AutomixModels::downloadRoformer,
                            trailing = {},
                        )
                    }
                }
            }
            SearchableSettingsGroup(search, header = "Multi-Threading & Performance") {
                val maxCores = remember { Runtime.getRuntime().availableProcessors().coerceIn(2, 8) }
                row("Multi-Thread Karaoke", "karaoke", "thread", "multi", "cpu", "parallel", "fast") {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = "Multi-Thread Separation",
                        subtitle = "Use multiple CPU threads for faster real-time stem separation",
                        trailing = {
                            IosSwitch(
                                checked = karaokeMultiThread,
                                onCheckedChange = AppSettings::setKaraokeMultiThreadEnabled,
                            )
                        },
                        onClick = { AppSettings.setKaraokeMultiThreadEnabled(!karaokeMultiThread) },
                    )
                }
                if (karaokeMultiThread) {
                    row("Karaoke CPU Threads", "karaoke", "threads", "cores", "cpu", "allocation") {
                        SliderRow(
                            icon = SfIcons.Tune,
                            title = "Worker Threads",
                            subtitle = "More threads separate faster; 2–4 threads keeps UI smooth on most phones",
                            value = "$karaokeThreads / $maxCores cores",
                            sliderValue = karaokeThreads.coerceIn(1, maxCores).toFloat(),
                            onSliderValue = { AppSettings.setKaraokeThreads(it.roundToInt()) },
                            valueRange = 1f..maxCores.toFloat(),
                            steps = (maxCores - 2).coerceAtLeast(0),
                        )
                    }
                }
            }
            SearchableSettingsGroup(search, header = "Advanced Allocation") {
                row("CPU Allocation Priority", "karaoke", "cpu", "allocation", "priority", "lag", "smooth", "background") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ROW_INSET, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "CPU Allocation",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Background keeps scrolling and animations lag-free while separating",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SegmentedControl(
                            options = listOf("Background", "Balanced", "Fast"),
                            selectedIndex = karaokeCpuPriority.coerceIn(0, 2),
                            onSelect = AppSettings::setKaraokeCpuPriority,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                row("Lookahead Buffer", "karaoke", "buffer", "ahead", "windows", "stutter", "precompute") {
                    SliderRow(
                        icon = SfIcons.Storage,
                        title = "Lookahead Buffer",
                        subtitle = "Higher buffer prevents audio cutouts; lower buffer uses less RAM",
                        value = "${karaokeAheadWindows}× (~${(karaokeAheadWindows * 7.3f).roundToInt()}s)",
                        sliderValue = karaokeAheadWindows.coerceIn(1, 4).toFloat(),
                        onSliderValue = { AppSettings.setKaraokeAheadWindows(it.roundToInt()) },
                        valueRange = 1f..4f,
                        steps = 2,
                    )
                }
                row("Low-Memory Mode", "karaoke", "memory", "ram", "arena", "onnx", "allocation") {
                    SettingsRow(
                        icon = SfIcons.Storage,
                        title = "Low-Memory Allocation",
                        subtitle = "Keep peak RAM lower (~0.85 GB) by disabling ONNX CPU arena caching",
                        trailing = {
                            IosSwitch(
                                checked = karaokeLowMemory,
                                onCheckedChange = AppSettings::setKaraokeLowMemoryMode,
                            )
                        },
                        onClick = { AppSettings.setKaraokeLowMemoryMode(!karaokeLowMemory) },
                    )
                }
                row("Force Enable Karaoke", "karaoke", "stems", "device", "ram", "cores", "bypass", "force") {
                    SettingsRow(
                        icon = SfIcons.Artist,
                        title = "Force Enable Karaoke",
                        subtitle = "Allow Karaoke stem separation on any device regardless of RAM, cores, or speed checks",
                        trailing = {
                            IosSwitch(
                                checked = bypassKaraokeDeviceSupport,
                                onCheckedChange = AppSettings::setBypassKaraokeDeviceSupport,
                            )
                        },
                        onClick = { AppSettings.setBypassKaraokeDeviceSupport(!bypassKaraokeDeviceSupport) },
                    )
                }
            }
        }

        if (shows(SettingsCategory.CONTENT_PREFERENCES)) SearchableSettingsGroup(search, header = stringResource(R.string.content_preferences)) {
            val customizeHomeTitle = stringResource(R.string.customize_home)
            row(customizeHomeTitle, "home", "layout", "sections", "reorder", "hide", "customize") {
                SettingsRow(
                    icon = SfIcons.DragHandle,
                    title = customizeHomeTitle,
                    subtitle = stringResource(R.string.customize_home_subtitle),
                    onClick = onCustomizeHome,
                )
            }
            val speedDialTitle = stringResource(R.string.speed_dial)
            row(speedDialTitle, "speed dial", "listen again", "grid", "home") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = speedDialTitle,
                    subtitle = stringResource(R.string.speed_dial_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = homeSpeedDial,
                            onCheckedChange = AppSettings::setHomeSpeedDial,
                        )
                    },
                    onClick = { AppSettings.setHomeSpeedDial(!homeSpeedDial) },
                )
            }
            val hideHomeChipsTitle = stringResource(R.string.hide_home_chips)
            row(hideHomeChipsTitle, "chips", "categories", "mood", "filter", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideHomeChipsTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideHomeChips,
                            onCheckedChange = AppSettings::setHideHomeChips,
                        )
                    },
                    onClick = { AppSettings.setHideHomeChips(!hideHomeChips) },
                )
            }
            val preferMusicOnlyTitle = stringResource(R.string.prefer_music_only)
            row(preferMusicOnlyTitle, "video", "audio", "music video", "convert", "song") {
                SettingsRow(
                    icon = SfIcons.Video,
                    title = preferMusicOnlyTitle,
                    subtitle = stringResource(R.string.prefer_music_only_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = preferMusicOnly,
                            onCheckedChange = AppSettings::setPreferMusicOnly,
                        )
                    },
                    onClick = { AppSettings.setPreferMusicOnly(!preferMusicOnly) },
                )
            }
            val hideRecentsTitle = stringResource(R.string.hide_recents)
            row(hideRecentsTitle, "recents", "recent", "history", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideRecentsTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideRecents,
                            onCheckedChange = AppSettings::setHideRecents,
                        )
                    },
                    onClick = { AppSettings.setHideRecents(!hideRecents) },
                )
            }
            val hideHomeVideosTitle = stringResource(R.string.hide_home_videos)
            row(hideHomeVideosTitle, "video", "music video", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideHomeVideosTitle,
                    subtitle = stringResource(R.string.hide_home_videos_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideHomeVideos,
                            onCheckedChange = AppSettings::setHideHomeVideos,
                        )
                    },
                    onClick = { AppSettings.setHideHomeVideos(!hideHomeVideos) },
                )
            }
            val hideTopPicksTitle = stringResource(R.string.hide_top_picks)
            row(hideTopPicksTitle, "top picks", "recommendations", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = hideTopPicksTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideTopPicks,
                            onCheckedChange = AppSettings::setHideTopPicks,
                        )
                    },
                    onClick = { AppSettings.setHideTopPicks(!hideTopPicks) },
                )
            }
            val hideHomeMoodsTitle = stringResource(R.string.hide_home_moods)
            row(hideHomeMoodsTitle, "mood", "moods", "find your mood", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.Star,
                    title = hideHomeMoodsTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideHomeMoods,
                            onCheckedChange = AppSettings::setHideHomeMoods,
                        )
                    },
                    onClick = { AppSettings.setHideHomeMoods(!hideHomeMoods) },
                )
            }
            val squareVideoThumbnailsTitle = stringResource(R.string.square_video_thumbnails)
            row(squareVideoThumbnailsTitle, "video", "thumbnail", "cover", "artwork", "player") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = squareVideoThumbnailsTitle,
                    subtitle = stringResource(R.string.square_video_thumbnails_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = squareVideoThumbnails,
                            onCheckedChange = AppSettings::setSquareVideoThumbnails,
                        )
                    },
                    onClick = { AppSettings.setSquareVideoThumbnails(!squareVideoThumbnails) },
                )
            }
        }

        if (shows(SettingsCategory.APPEARANCE)) {
            SearchableSettingsGroup(search, header = stringResource(R.string.player_theme)) {
                val playerThemeTitle = stringResource(R.string.player_theme)
                row(playerThemeTitle, "background", "player", "poster", "default") {
                    SettingsRow(
                        icon = SfIcons.MusicNote,
                        title = playerThemeTitle,
                        subtitle = playerTheme.description(),
                    )
                    val availablePlayerThemes = remember {
                        listOf(PlayerTheme.DEFAULT, PlayerTheme.POSTER, PlayerTheme.MELZO)
                    }
                    SegmentedControl(
                        options = availablePlayerThemes.map { it.localizedLabel() },
                        selectedIndex = availablePlayerThemes.indexOf(playerTheme).coerceAtLeast(0),
                        onSelect = { AppSettings.setPlayerTheme(availablePlayerThemes[it]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                if (playerTheme == PlayerTheme.POSTER) {
                    val visualizerTitle = stringResource(R.string.poster_visualizer)
                    row(visualizerTitle, "poster", "visualizer", "spectrum", "bars", "dots", divided = false) {
                        SettingsSubRow(
                            title = visualizerTitle,
                            checked = posterVisualizer,
                            onCheckedChange = AppSettings::setPosterVisualizer,
                        )
                    }
                    if (posterVisualizer) {
                        val intensityTitle = stringResource(R.string.poster_visualizer_intensity)
                        val intensityPct = "${(posterVisualizerScale * 100f).roundToInt()}%"
                        row(intensityTitle, "poster", "visualizer", "height", "intensity", "scale", divided = false) {
                            SettingsRow(
                                icon = Icons.Rounded.GraphicEq,
                                title = intensityTitle,
                                value = intensityPct,
                            )
                            GlasmioSettingsSlider(
                                value = posterVisualizerScale,
                                valueRange = 0.4f..1.8f,
                                onValueChange = AppSettings::setPosterVisualizerScale,
                                modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                            )
                        }
                    }
                    val seekArcTitle = stringResource(R.string.poster_seek_arc)
                    row(seekArcTitle, "poster", "seek", "ring", "arc", divided = false) {
                        SettingsSubRow(
                            title = seekArcTitle,
                            checked = posterSeekArc,
                            onCheckedChange = AppSettings::setPosterSeekArc,
                        )
                    }
                    val bgTitle = stringResource(R.string.poster_background)
                    row(bgTitle, "poster", "background", "gradient", "black", divided = false) {
                        SettingsRow(
                            icon = SfIcons.Gradient,
                            title = bgTitle,
                            value = posterBackground.localizedLabel(),
                        )
                        SegmentedControl(
                            options = PosterBackgroundStyle.entries.map { it.localizedLabel() },
                            selectedIndex = PosterBackgroundStyle.entries.indexOf(posterBackground),
                            onSelect = { AppSettings.setPosterBackground(PosterBackgroundStyle.entries[it]) },
                            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    }
                }
            }

            SearchableSettingsGroup(search, header = stringResource(R.string.theme)) {
                val themeTitle = stringResource(R.string.theme)
                row(themeTitle, "dark mode", "light mode") {
                    SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                    val standardThemes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                    SegmentedControl(
                        options = standardThemes.map { it.localizedLabel() },
                        selectedIndex = standardThemes.indexOf(theme).coerceAtLeast(0),
                        onSelect = { AppSettings.setThemeMode(standardThemes[it]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                val stormFontTitle = "Storm Font"
                val activeStormFontName by com.music.storm.data.fonts.StormFontRepository.activeFontName.collectAsStateWithLifecycle()
                row(stormFontTitle, "font", "nerd", "custom", "marketplace", "ttf", "otf", "typeface") {
                    SettingsRow(
                        icon = SfIcons.Font,
                        title = stormFontTitle,
                        subtitle = "Custom fonts & Nerd Fonts marketplace",
                        value = activeStormFontName ?: "SF Pro Display",
                        onClick = onOpenStormFonts,
                    )
                }
            }

            SearchableSettingsGroup(search, header = stringResource(R.string.liquid_glass)) {
                val performanceModeActive = !liquidGlass && reduceDynamicBlur
                val togglePerformanceMode: (Boolean) -> Unit = { enabled ->
                    if (enabled) {
                        AppSettings.setLiquidGlass(false)
                        AppSettings.setProgressiveBlur(false)
                        AppSettings.setReduceDynamicBlur(true)
                    } else {
                        AppSettings.setReduceDynamicBlur(false)
                        if (liquidGlassSupported) AppSettings.setLiquidGlass(true)
                    }
                }
                val performanceModeTitle = "Low End Mode"
                row(
                    performanceModeTitle,
                    "low end", "low-end", "performance", "disable", "no glass", "solid", "grey", "gray", "fast", "fps", "battery", "simple", "glasmio",
                ) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = performanceModeTitle,
                        subtitle = "Disable Liquid Glass and live blurs; use solid grey surfaces and simple animations",
                        trailing = {
                            IosSwitch(
                                checked = performanceModeActive,
                                onCheckedChange = togglePerformanceMode,
                            )
                        },
                        onClick = { togglePerformanceMode(!performanceModeActive) },
                    )
                }
                val liquidGlassTitle = stringResource(R.string.liquid_glass)
                row(liquidGlassTitle, "glasmio", "navigation", "navbar", "bottom bar", "tabs", "glass", "blur") {
                    SettingsRow(
                        icon = SfIcons.AutoAwesome,
                        title = liquidGlassTitle,
                        subtitle = stringResource(
                            if (liquidGlassSupported) {
                                R.string.liquid_glass_subtitle
                            } else {
                                R.string.liquid_glass_unavailable
                            },
                        ),
                        enabled = liquidGlassSupported,
                        trailing = {
                            IosSwitch(
                                checked = liquidGlass,
                                onCheckedChange = AppSettings::setLiquidGlass,
                                enabled = liquidGlassSupported,
                            )
                        },
                        onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                    )
                }
                val glassEngineLabel = when (liquidGlassMode) {
                    LiquidGlassMode.LEGACY -> "Legacy"
                    LiquidGlassMode.ADVANCED -> "Glasmio"
                    LiquidGlassMode.ZENITH -> "Zenith"
                }
                val glassEngineRowTitle = "Glass Engine"
                row(
                    glassEngineRowTitle,
                    "legacy", "glasmio", "zenith", "bitchord", "glass", "liquid", "navbar", "mini player",
                ) {
                    SettingsRow(
                        icon = when (liquidGlassMode) {
                            LiquidGlassMode.LEGACY -> SfIcons.BlurOn
                            LiquidGlassMode.ADVANCED -> com.music.storm.ui.icons.LiquidGlassIcons.PresetPanes
                            LiquidGlassMode.ZENITH -> SfIcons.AutoAwesome
                        },
                        title = glassEngineRowTitle,
                        subtitle = when (liquidGlassMode) {
                            LiquidGlassMode.LEGACY -> "Lightweight BitChord glass engine"
                            LiquidGlassMode.ADVANCED -> "Glasmio native iOS Liquid Glass"
                            LiquidGlassMode.ZENITH -> "Zenith iOS 27 glass with AGSL rim & full tuning"
                        },
                        value = glassEngineLabel,
                        enabled = liquidGlassSupported && liquidGlass,
                    )
                    SegmentedControl(
                        options = listOf("Legacy", "Glasmio", "Zenith"),
                        selectedIndex = when (liquidGlassMode) {
                            LiquidGlassMode.LEGACY -> 0
                            LiquidGlassMode.ADVANCED -> 1
                            LiquidGlassMode.ZENITH -> 2
                        },
                        onSelect = { idx ->
                            AppSettings.setLiquidGlassMode(
                                when (idx) {
                                    0 -> LiquidGlassMode.LEGACY
                                    1 -> LiquidGlassMode.ADVANCED
                                    else -> LiquidGlassMode.ZENITH
                                },
                            )
                        },
                        enabled = liquidGlassSupported && liquidGlass,
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                val advancedLiquidGlassTitle = "Liquid Glass Settings"
                row(
                    advancedLiquidGlassTitle,
                    "glass", "diffusion", "clear", "tinted", "tint", "optics", "glasmio", "zenith", "legacy",
                    "clarity", "preset", "indicator", "rim", "refraction",
                    "reduce animation", "reduce dynamic blur", "blend", "progressive blur",
                ) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = advancedLiquidGlassTitle,
                        subtitle = "Customize Legacy, Glasmio, and Zenith glass optics & layout",
                        value = glassEngineLabel,
                        enabled = liquidGlassSupported && liquidGlass,
                        onClick = onOpenAdvancedLiquidGlass,
                    )
                }
            }

            SearchableSettingsGroup(search, header = stringResource(R.string.full_screen_cover_art)) {
                if (fullBleedArtworkAvailable(windowWidth)) {
                    val fullScreenCoverArtTitle = stringResource(R.string.full_screen_cover_art)
                    row(fullScreenCoverArtTitle, "artwork", "player") {
                        SettingsRow(
                            icon = SfIcons.Fullscreen,
                            title = fullScreenCoverArtTitle,
                            subtitle = stringResource(R.string.full_screen_cover_art_subtitle),
                            trailing = {
                                IosSwitch(
                                    checked = fullBleedArtwork,
                                    onCheckedChange = AppSettings::setFullBleedArtwork,
                                )
                            },
                            onClick = { AppSettings.setFullBleedArtwork(!fullBleedArtwork) },
                        )
                    }
                    if (fullBleedArtwork) {
                        row("3:4 Cover Art", "4:3", "3:4", "portrait", "cover", "artwork", divided = false) {
                            SettingsRow(
                                icon = AspectRatio34Icon,
                                title = "3:4 Cover Art",
                                subtitle = "Display full-screen album artwork in a taller 3:4 portrait frame",
                                trailing = {
                                    IosSwitch(
                                        checked = portraitCoverArt,
                                        onCheckedChange = AppSettings::setPortraitCoverArt,
                                    )
                                },
                                onClick = { AppSettings.setPortraitCoverArt(!portraitCoverArt) },
                            )
                        }
                    }
                }
                val fullScreenDetailCoverTitle = stringResource(R.string.full_screen_detail_cover)
                row(fullScreenDetailCoverTitle, "artwork", "album", "playlist", "cover") {
                    SettingsRow(
                        icon = SfIcons.Fullscreen,
                        title = fullScreenDetailCoverTitle,
                        subtitle = stringResource(R.string.full_screen_detail_cover_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = fullBleedDetailArtwork,
                                onCheckedChange = AppSettings::setFullBleedDetailArtwork,
                            )
                        },
                        onClick = { AppSettings.setFullBleedDetailArtwork(!fullBleedDetailArtwork) },
                    )
                }
                val showTotalDurationTitle = stringResource(R.string.show_total_duration)
                row(showTotalDurationTitle, "seek bar", "remaining time", "duration", "song length") {
                    SettingsRow(
                        icon = SfIcons.Clock,
                        title = showTotalDurationTitle,
                        subtitle = stringResource(R.string.show_total_duration_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = showTotalDuration,
                                onCheckedChange = AppSettings::setShowTotalDuration,
                            )
                        },
                        onClick = { AppSettings.setShowTotalDuration(!showTotalDuration) },
                    )
                }
            val animatedCoverArtTitle = stringResource(R.string.animated_cover_art)
            // Carries the keywords of the rows that only appear once it is on,
            // so searching "spotify" with animated covers switched off turns up
            // the switch that brings the Spotify row back rather than nothing.
            row(animatedCoverArtTitle, "canvas", "video", "spotify") {
                SettingsRow(
                    icon = SfIcons.Animation,
                    title = animatedCoverArtTitle,
                    subtitle = stringResource(R.string.animated_cover_art_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = animatedCanvas,
                            onCheckedChange = AppSettings::setAnimatedCanvas,
                        )
                    },
                    onClick = { AppSettings.setAnimatedCanvas(!animatedCanvas) },
                )
            }
            // Reads as part of the Animated cover art option above it, not
            // as a separate setting. Nothing to narrow while the clip itself
            // is off. Defaults to off: a clip loops for as long as its track
            // plays, so on cellular this is not a one-time video cost but
            // that cost repeated on every loop — see AppSettings.canvasOverCellular.
            if (animatedCanvas) {
                val disableArtistVideoTitle = stringResource(R.string.disable_artist_video)
                row(disableArtistVideoTitle, "artist", "video", "loop", "canvas", "still", divided = false) {
                    SettingsRow(
                        icon = SfIcons.VisibilityOff,
                        title = disableArtistVideoTitle,
                        subtitle = stringResource(R.string.disable_artist_video_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = disableArtistVideo,
                                onCheckedChange = AppSettings::setDisableArtistVideo,
                            )
                        },
                        onClick = { AppSettings.setDisableArtistVideo(!disableArtistVideo) },
                    )
                }
                val coverCellularTitle = stringResource(R.string.animated_cover_cellular)
                row(coverCellularTitle, "canvas", "cellular", divided = false) {
                    SettingsSubRow(
                        title = coverCellularTitle,
                        checked = canvasOverCellular,
                        onCheckedChange = AppSettings::setCanvasOverCellular,
                    )
                }
                val spotifyCanvasTitle = stringResource(R.string.integrate_spotify_canvas)
                row(spotifyCanvasTitle, "spotify", "canvas", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSpotifyCanvasAuth)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = spotifyCanvasTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            val artistSignaturesTitle = stringResource(R.string.artist_signatures)
            row(artistSignaturesTitle, "signature", "artist", "logo") {
                SettingsRow(
                    icon = SfIcons.Draw,
                    title = artistSignaturesTitle,
                    subtitle = stringResource(R.string.artist_signatures_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = signatureApiEnabled,
                            onCheckedChange = AppSettings::setSignatureApiEnabled,
                        )
                    },
                    onClick = { AppSettings.setSignatureApiEnabled(!signatureApiEnabled) },
                )
            }
            if (signatureApiEnabled) {
                val signatureUrlTitle = stringResource(R.string.artist_signatures_url)
                row(signatureUrlTitle, "signature", "api", "url", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditSignatureApi)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = signatureApiUrl.ifBlank {
                                stringResource(R.string.artist_signatures_unconfigured)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            // This row replaced the old "Synced lyrics" switch, which is still
            // the setting that turns the lookup itself off. Someone who switched
            // that off before the change would be left without lyrics and no
            // row to bring them back, so the line counts as hidden while
            // either is set, and showing it turns lyrics back on too.
            val lyricsHidden = hideLyricsPreview || !syncedLyrics
            val setLyricsHidden: (Boolean) -> Unit = { hide ->
                AppSettings.setHideLyricsPreview(hide)
                if (!hide && !syncedLyrics) AppSettings.setSyncedLyrics(true)
            }
            val hideLyricsTitle = stringResource(R.string.hide_lyrics_preview)
            row(hideLyricsTitle, "lyrics", "hide", "preview", "synced", "translation", "lrclib") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideLyricsTitle,
                    subtitle = stringResource(R.string.hide_lyrics_preview_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lyricsHidden,
                            onCheckedChange = setLyricsHidden,
                        )
                    },
                    onClick = { setLyricsHidden(!lyricsHidden) },
                )
            }
            // Nothing to choose between while the feature is off, and the
            // sources are third-party services being reached on the user's
            // connection — which is the part worth being able to narrow.
            if (syncedLyrics) {
                val lyricsBlurTitle = stringResource(R.string.blur_unfocused_lyrics)
                row(lyricsBlurTitle, "lyrics", "blur") {
                    SettingsRow(
                        icon = SfIcons.BlurOn,
                        title = lyricsBlurTitle,
                        subtitle = stringResource(R.string.blur_unfocused_lyrics_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = lyricsBlur,
                                onCheckedChange = AppSettings::setLyricsBlur,
                            )
                        },
                        onClick = { AppSettings.setLyricsBlur(!lyricsBlur) },
                    )
                }
                val lyricsSourcesTitle = stringResource(R.string.lyrics_sources)
                row(lyricsSourcesTitle, "lyrics", "lrclib") {
                    SettingsRow(
                        icon = SfIcons.Language,
                        title = lyricsSourcesTitle,
                        subtitle = lyricsSources
                            .sortedBy { it.ordinal }
                            .joinToString(", ") { it.label }
                            .ifEmpty { stringResource(R.string.no_lyrics_sources_enabled) },
                        trailing = { Chevron() },
                        onClick = onLyricsSources,
                    )
                }
                val translationLanguageTitle = stringResource(R.string.translation_language)
                row(translationLanguageTitle, "lyrics", "translate") {
                    SettingsRow(
                        icon = SfIcons.Translate,
                        title = translationLanguageTitle,
                        subtitle = if (translationLanguage.isBlank()) {
                            stringResource(R.string.translation_language_subtitle)
                        } else {
                            translationLanguageName(
                                translationLanguage,
                                AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault(),
                            )
                        },
                        trailing = { Chevron() },
                        onClick = onTranslationLanguage,
                    )
                }
            }
        }
        }

        if (shows(SettingsCategory.LOCK_SCREEN)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.lock_screen),
            footer = stringResource(R.string.lock_screen_footer),
        ) {
            val lockScreenPlayerTitle = stringResource(R.string.lock_screen_player)
            row(lockScreenPlayerTitle, "lock screen", "lockscreen", "keyguard", "player") {
                val lockContext = LocalContext.current
                var lockAccess by remember { mutableStateOf(com.music.storm.ui.lockscreen.LockScreenAccess.granted(lockContext)) }
                var enableOnReturn by rememberSaveable { mutableStateOf(false) }
                androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    lockAccess = com.music.storm.ui.lockscreen.LockScreenAccess.granted(lockContext)
                    if (enableOnReturn) {
                        enableOnReturn = false
                        if (lockAccess) AppSettings.setLockScreenPlayer(true)
                    }
                }
                val setLockScreenPlayer: (Boolean) -> Unit = { on ->
                    when {
                        !on -> AppSettings.setLockScreenPlayer(false)
                        lockAccess -> AppSettings.setLockScreenPlayer(true)
                        else -> {
                            enableOnReturn = true
                            com.music.storm.ui.lockscreen.LockScreenAccess.openNextMissing(lockContext)
                        }
                    }
                }
                SettingsRow(
                    icon = SfIcons.Lock,
                    title = lockScreenPlayerTitle,
                    subtitle = stringResource(R.string.lock_screen_player_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenPlayer,
                            onCheckedChange = setLockScreenPlayer,
                        )
                    },
                    onClick = { setLockScreenPlayer(!lockScreenPlayer) },
                )
                if (lockScreenPlayer && !lockAccess) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { com.music.storm.ui.lockscreen.LockScreenAccess.openNextMissing(lockContext) }
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.lock_screen_player_permission),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.lock_screen_player_permission_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Chevron()
                    }
                }
            }
            val lockScreenWhenPausedTitle = stringResource(R.string.lock_screen_when_paused)
            row(lockScreenWhenPausedTitle, "paused", "lock screen") {
                SettingsRow(
                    icon = SfIcons.PlayCircle,
                    title = lockScreenWhenPausedTitle,
                    subtitle = stringResource(R.string.lock_screen_when_paused_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenWhenPaused,
                            onCheckedChange = AppSettings::setLockScreenWhenPaused,
                            enabled = lockScreenPlayer,
                        )
                    },
                    onClick = { if (lockScreenPlayer) AppSettings.setLockScreenWhenPaused(!lockScreenWhenPaused) },
                )
            }
            val lockScreenClockTitle = stringResource(R.string.lock_screen_clock)
            row(lockScreenClockTitle, "clock", "time", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Clock,
                    title = lockScreenClockTitle,
                    subtitle = stringResource(R.string.lock_screen_clock_subtitle),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.lock_screen_clock_large),
                        stringResource(R.string.lock_screen_clock_compact),
                    ),
                    selectedIndex = if (lockScreenLargeClock) 0 else 1,
                    onSelect = { AppSettings.setLockScreenLargeClock(it == 0) },
                    enabled = lockScreenPlayer,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val lockScreenAnimatedArtworkTitle = stringResource(R.string.lock_screen_animated_artwork)
            row(lockScreenAnimatedArtworkTitle, "canvas", "animated", "video", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Animation,
                    title = lockScreenAnimatedArtworkTitle,
                    subtitle = stringResource(R.string.lock_screen_animated_artwork_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenAnimatedArtwork,
                            onCheckedChange = AppSettings::setLockScreenAnimatedArtwork,
                            enabled = lockScreenPlayer,
                        )
                    },
                    onClick = { if (lockScreenPlayer) AppSettings.setLockScreenAnimatedArtwork(!lockScreenAnimatedArtwork) },
                )
            }
            val lockScreenTallArtworkTitle = stringResource(R.string.lock_screen_tall_artwork)
            row(lockScreenTallArtworkTitle, "artwork", "portrait", "cover", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Fullscreen,
                    title = lockScreenTallArtworkTitle,
                    subtitle = stringResource(R.string.lock_screen_tall_artwork_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenTallArtwork,
                            onCheckedChange = AppSettings::setLockScreenTallArtwork,
                            enabled = lockScreenPlayer,
                        )
                    },
                    onClick = { if (lockScreenPlayer) AppSettings.setLockScreenTallArtwork(!lockScreenTallArtwork) },
                )
            }
            val lockScreenQuickActionsTitle = stringResource(R.string.lock_screen_quick_actions)
            row(lockScreenQuickActionsTitle, "flashlight", "torch", "camera", "lock screen") {
                SettingsRow(
                    icon = SfIcons.SmartButton,
                    title = lockScreenQuickActionsTitle,
                    subtitle = stringResource(R.string.lock_screen_quick_actions_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenQuickActions,
                            onCheckedChange = AppSettings::setLockScreenQuickActions,
                            enabled = lockScreenPlayer,
                        )
                    },
                    onClick = { if (lockScreenPlayer) AppSettings.setLockScreenQuickActions(!lockScreenQuickActions) },
                )
            }
            val lockScreenKeepAwakeTitle = stringResource(R.string.lock_screen_keep_awake)
            row(lockScreenKeepAwakeTitle, "awake", "screen on", "timeout", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Brightness,
                    title = lockScreenKeepAwakeTitle,
                    subtitle = stringResource(R.string.lock_screen_keep_awake_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockScreenKeepAwake,
                            onCheckedChange = AppSettings::setLockScreenKeepAwake,
                            enabled = lockScreenPlayer,
                        )
                    },
                    onClick = { if (lockScreenPlayer) AppSettings.setLockScreenKeepAwake(!lockScreenKeepAwake) },
                )
            }
        }

        if (shows(SettingsCategory.LOCAL_MUSIC)) SearchableSettingsGroup(search, header = stringResource(R.string.local_music)) {
            val localMusicFolderTitle = stringResource(R.string.local_music_folder)
            row(localMusicFolderTitle, "folder", "offline", "files") {
                SettingsRow(
                    icon = SfIcons.Folder,
                    title = localMusicFolderTitle,
                    subtitle = LocalMediaRepository.selectedFolderLabel(localMusicFolderUri)
                        ?: stringResource(R.string.all_audio_folders),
                    onClick = { localMusicFolderPicker.launch(null) },
                )
            }
            if (localMusicFolderUri.isNotBlank()) {
                val useAllAudioFoldersTitle = stringResource(R.string.use_all_audio_folders)
                row(useAllAudioFoldersTitle, "folder") {
                    SettingsRow(
                        icon = SfIcons.LibraryMusic,
                        title = useAllAudioFoldersTitle,
                        subtitle = stringResource(R.string.use_all_audio_folders_subtitle),
                        onClick = { AppSettings.setLocalMusicFolderUri("") },
                    )
                }
            }
            val filterNonMusicAudioTitle = stringResource(R.string.filter_non_music_audio)
            row(filterNonMusicAudioTitle, "podcast", "recording") {
                SettingsRow(
                    icon = SfIcons.FilterAlt,
                    title = filterNonMusicAudioTitle,
                    subtitle = stringResource(R.string.filter_non_music_audio_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = filterNonMusicAudio,
                            onCheckedChange = AppSettings::setFilterNonMusicAudio,
                        )
                    },
                    onClick = { AppSettings.setFilterNonMusicAudio(!filterNonMusicAudio) },
                )
            }
        }

        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        if (shows(SettingsCategory.STORAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.storage)) {
            val showCacheFolderTitle = stringResource(R.string.show_cache_folder)
            row(showCacheFolderTitle, "cache", "cached songs", "library", "folder") {
                SettingsRow(
                    icon = SfIcons.Cached,
                    title = showCacheFolderTitle,
                    subtitle = stringResource(R.string.show_cache_folder_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showCacheFolder,
                            onCheckedChange = AppSettings::setShowCacheFolder,
                        )
                    },
                    onClick = { AppSettings.setShowCacheFolder(!showCacheFolder) },
                )
            }
            val songCacheLimitTitle = stringResource(R.string.song_cache_limit)
            row(songCacheLimitTitle, "cache", "space", "unlimited") {
                SliderRow(
                    icon = SfIcons.Storage,
                    title = songCacheLimitTitle,
                    subtitle = when {
                        cacheUnlimited -> stringResource(R.string.song_cache_unlimited_subtitle)
                        cacheLimitMb > CACHE_WARNING_MB ->
                            stringResource(R.string.song_cache_large_subtitle, cacheLimitLabel)
                        else -> stringResource(R.string.song_cache_limit_subtitle)
                    },
                    value = cacheLimitLabel,
                    sliderValue = cacheLimitMb.toFloat(),
                    onSliderValue = {
                        AppSettings.setAudioCacheLimitBytes(it.roundToInt().toLong() * 1024 * 1024)
                    },
                    valueRange = (AppSettings.DEFAULT_CACHE_LIMIT_BYTES / (1024 * 1024)).toFloat()..
                        CACHE_UNLIMITED_STOP_MB.toFloat(),
                    steps = 19,
                )
            }
            val clearSongCacheTitle = stringResource(R.string.clear_song_cache)
            row(clearSongCacheTitle, "cache", "free space") {
                SettingsRow(
                    icon = SfIcons.DeleteSweep,
                    title = clearSongCacheTitle,
                    subtitle = stringResource(R.string.clear_song_cache_subtitle),
                    onClick = { confirmClearSongCache = true },
                )
            }
            val clearImageCacheTitle = stringResource(R.string.clear_image_cache)
            row(clearImageCacheTitle, "cache", "artwork", "free space") {
                SettingsRow(
                    icon = SfIcons.DeleteSweep,
                    title = clearImageCacheTitle,
                    subtitle = stringResource(R.string.clear_image_cache_subtitle),
                    onClick = { confirmClearImageCache = true },
                )
            }
            val clearLyricsCacheTitle = stringResource(R.string.clear_lyrics_cache)
            row(clearLyricsCacheTitle, "lyrics", "cache", "delete", "clear", "free space") {
                SettingsRow(
                    icon = SfIcons.DeleteSweep,
                    title = clearLyricsCacheTitle,
                    subtitle = stringResource(R.string.clear_lyrics_cache_subtitle),
                    onClick = { confirmClearLyricsCache = true },
                )
            }
            val cachedLyricsTitle = stringResource(R.string.cached_lyrics)
            row(cachedLyricsTitle, "lyrics", "cache", "view", "delete", "storage") {
                SettingsRow(
                    icon = SfIcons.Notes,
                    title = cachedLyricsTitle,
                    subtitle = stringResource(
                        R.string.cached_lyrics_count_size,
                        cachedLyricsEntries.size,
                        com.music.storm.ui.components.formatLyricsBytes(cachedLyricsBytes),
                    ),
                    onClick = { showCachedLyricsDialog = true },
                )
            }
        }

        if (shows(SettingsCategory.NETWORK)) SearchableSettingsGroup(search, header = stringResource(R.string.network)) {
            val proxyTitle = stringResource(R.string.proxy)
            val proxySubtitle = when {
                !proxyEnabled -> stringResource(R.string.proxy_off)
                proxyHost.isBlank() || proxyPort == 0 -> stringResource(R.string.proxy_not_configured)
                else -> "${proxyProtocol.name} · $proxyHost:$proxyPort"
            }
            row(proxyTitle, "proxy", "http", "https", "socks", "socks5", "network", "vpn") {
                SettingsRow(
                    icon = SfIcons.Wifi,
                    title = proxyTitle,
                    subtitle = proxySubtitle,
                    value = stringResource(if (proxyEnabled) R.string.proxy_on else R.string.off),
                    onClick = onEditProxy,
                )
            }
            val dnsTitle = "DNS Resolver"
            row(
                dnsTitle,
                "dns", "doh", "dot", "cloudflare", "1.1.1.1", "google", "8.8.8.8",
                "quad9", "9.9.9.9", "adguard", "uncensored", "network", "proxy", "unblock",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.Dns,
                    title = dnsTitle,
                    value = dnsProvider.displayName,
                    onClick = { showDnsSheet = true },
                )
            }
        }

        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = stringResource(R.string.your_data)) {
            val replayTitle = stringResource(R.string.replay)
            row(replayTitle, "stats", "history", "wrapped") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = replayTitle,
                    subtitle = stringResource(R.string.replay_subtitle),
                    onClick = onOpenReplay,
                )
            }
            val workOutGenresTitle = stringResource(R.string.work_out_genres)
            row(workOutGenresTitle, "genre", "replay") {
                SettingsRow(
                    icon = SfIcons.LocalOffer,
                    title = workOutGenresTitle,
                    subtitle = if (replayGenres) {
                        stringResource(R.string.replay_genres_enabled_subtitle)
                    } else {
                        stringResource(R.string.replay_genres_disabled_subtitle)
                    },
                    trailing = {
                        IosSwitch(
                            checked = replayGenres,
                            onCheckedChange = AppSettings::setReplayGenres,
                        )
                    },
                    onClick = { AppSettings.setReplayGenres(!replayGenres) },
                )
            }
            val exportDataTitle = stringResource(R.string.export_data)
            row(exportDataTitle, "backup") {
                SettingsRow(
                    icon = SfIcons.FileUpload,
                    title = exportDataTitle,
                    subtitle = exportStatus ?: stringResource(R.string.export_data_subtitle),
                    onClick = { exportPicker.launch(Backup.suggestedName()) },
                )
            }
            val importDataTitle = stringResource(R.string.import_data)
            row(importDataTitle, "backup", "restore") {
                SettingsRow(
                    icon = SfIcons.FileDownload,
                    title = importDataTitle,
                    subtitle = importStatus ?: stringResource(R.string.import_data_subtitle),
                    onClick = { confirmImport = true },
                )
            }
            val driveBackupTitle = stringResource(R.string.drive_backup_title)
            row(driveBackupTitle, "backup", "restore", "google", "drive", "cloud") {
                DriveBackupSettingsRow(title = driveBackupTitle, onClick = onDriveBackup)
            }
            row("Migrate from BitChord", "bitchord", "migrate", "import", "backup", "restore") {
                SettingsRow(
                    iconContent = {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.ic_bitchord_logo),
                            contentDescription = "BitChord",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(ICON_SIZE)
                                .clip(RoundedCornerShape(7.dp)),
                        )
                    },
                    title = "Migrate from BitChord",
                    subtitle = bitChordMigrationStatus ?: "Import & preview your BitChord backup automatically",
                    onClick = { activeMigrationDialog = Backup.MigrationSource.BITCHORD },
                )
            }
            row("Migrate from ReChord", "rechord", "migrate", "import", "backup", "restore") {
                SettingsRow(
                    iconContent = {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.ic_rechord_logo),
                            contentDescription = "ReChord",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(ICON_SIZE)
                                .clip(RoundedCornerShape(7.dp)),
                        )
                    },
                    title = "Migrate from ReChord",
                    subtitle = reChordMigrationStatus ?: "Import & preview your ReChord backup automatically",
                    onClick = { activeMigrationDialog = Backup.MigrationSource.RECHORD },
                )
            }
        }

        // No footer: it only restated the stop-on-close row's own subtitle,
        // which sits four rows above it and says the same thing in fewer words.
        if (shows(SettingsCategory.MISCELLANEOUS)) SearchableSettingsGroup(search, header = stringResource(R.string.miscellaneous)) {
            val keepScreenOnTitle = stringResource(R.string.keep_screen_on)
            row(keepScreenOnTitle, "screen", "awake", "timeout", "display", "player") {
                SettingsRow(
                    icon = SfIcons.Brightness,
                    title = keepScreenOnTitle,
                    subtitle = stringResource(R.string.keep_screen_on_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = keepScreenOn,
                            onCheckedChange = AppSettings::setKeepScreenOn,
                        )
                    },
                    onClick = { AppSettings.setKeepScreenOn(!keepScreenOn) },
                )
            }
            val playNextOnSwipeTitle = stringResource(R.string.play_next_on_swipe)
            row(playNextOnSwipeTitle, "swipe", "queue") {
                SettingsRow(
                    icon = SfIcons.PlaylistPlay,
                    title = playNextOnSwipeTitle,
                    subtitle = if (swipeToPlayNext) {
                        stringResource(R.string.swipe_plays_next)
                    } else {
                        stringResource(R.string.swipe_adds_to_queue)
                    },
                    trailing = {
                        IosSwitch(
                            checked = swipeToPlayNext,
                            onCheckedChange = AppSettings::setSwipeToPlayNext,
                        )
                    },
                    onClick = { AppSettings.setSwipeToPlayNext(!swipeToPlayNext) },
                )
            }
            val dontRepeatSongsTitle = stringResource(R.string.dont_repeat_songs)
            row(dontRepeatSongsTitle, "radio", "suggestions") {
                SettingsRow(
                    icon = SfIcons.History,
                    title = dontRepeatSongsTitle,
                    subtitle = stringResource(R.string.dont_repeat_songs_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = dontRepeatSuggestions,
                            onCheckedChange = AppSettings::setDontRepeatSuggestions,
                        )
                    },
                    onClick = { AppSettings.setDontRepeatSuggestions(!dontRepeatSuggestions) },
                )
            }
            val stopMusicOnCloseTitle = stringResource(R.string.stop_music_on_close)
            row(stopMusicOnCloseTitle, "notification", "background") {
                SettingsRow(
                    icon = SfIcons.MusicOff,
                    title = stopMusicOnCloseTitle,
                    subtitle = stringResource(R.string.stop_music_on_close_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = stopOnTaskRemoved,
                            onCheckedChange = AppSettings::setStopOnTaskRemoved,
                        )
                    },
                    onClick = { AppSettings.setStopOnTaskRemoved(!stopOnTaskRemoved) },
                )
            }
            val hideVolumeBarTitle = stringResource(R.string.hide_volume_bar)
            row(hideVolumeBarTitle, "volume", "player") {
                SettingsRow(
                    icon = SfIcons.VolumeOff,
                    title = hideVolumeBarTitle,
                    subtitle = stringResource(R.string.hide_volume_bar_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideVolumeBar,
                            onCheckedChange = AppSettings::setHideVolumeBar,
                        )
                    },
                    onClick = { AppSettings.setHideVolumeBar(!hideVolumeBar) },
                )
            }
            val showQueueHistoryTitle = stringResource(R.string.show_queue_history)
            row(showQueueHistoryTitle, "player", "queue", "history", "previously played") {
                SettingsRow(
                    icon = SfIcons.History,
                    title = showQueueHistoryTitle,
                    subtitle = stringResource(R.string.show_queue_history_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showQueueHistory,
                            onCheckedChange = AppSettings::setShowQueueHistory,
                        )
                    },
                    onClick = { AppSettings.setShowQueueHistory(!showQueueHistory) },
                )
            }
            val hideSongStatusTitle = stringResource(R.string.hide_song_status)
            row(hideSongStatusTitle, "player", "playing from", "played by") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideSongStatusTitle,
                    subtitle = stringResource(R.string.hide_song_status_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideSongStatus,
                            onCheckedChange = AppSettings::setHideSongStatus,
                        )
                    },
                    onClick = { AppSettings.setHideSongStatus(!hideSongStatus) },
                )
            }
            val smartAlignmentTitle = stringResource(R.string.smart_version_alignment)
            row(smartAlignmentTitle, "alignment", "sync", "waveform", "video", "audio", "skit", "intro") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = smartAlignmentTitle,
                    subtitle = stringResource(R.string.smart_version_alignment_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = smartVersionAlignment,
                            onCheckedChange = AppSettings::setSmartVersionAlignment,
                        )
                    },
                    onClick = { AppSettings.setSmartVersionAlignment(!smartVersionAlignment) },
                )
            }
            val bestPartTitle = stringResource(R.string.show_best_part)
            row(bestPartTitle, "best part", "chorus", "skip", "replayed", "highlight") {
                SettingsRow(
                    icon = SfIcons.MusicNote,
                    title = bestPartTitle,
                    subtitle = stringResource(R.string.show_best_part_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = bestPart,
                            onCheckedChange = AppSettings::setShowBestPart,
                        )
                    },
                    onClick = { AppSettings.setShowBestPart(!bestPart) },
                )
            }
            val showNerdStatsTitle = stringResource(R.string.show_nerd_stats)
            row(showNerdStatsTitle, "debug", "bitrate", "codec") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = showNerdStatsTitle,
                    subtitle = stringResource(R.string.show_nerd_stats_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = nerdStats,
                            onCheckedChange = AppSettings::setShowNerdStats,
                        )
                    },
                    onClick = { AppSettings.setShowNerdStats(!nerdStats) },
                )
            }
            val appIconTitle = stringResource(R.string.app_icon)
            row(appIconTitle, "icon", "launcher", "logo") {
                var selectedIcon by remember { mutableStateOf(AppIcon.current(context)) }
                SettingsRow(icon = SfIcons.Apps, title = appIconTitle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon.entries.forEach { option ->
                        val selected = option == selectedIcon
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedIcon = option
                                    AppIcon.apply(context, option)
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // A glass foreground holds the finished icon in its own shape on the
                            // central 72 of 108 dp: scaled 1.5× it fills the tile as designed.
                            // Only the default goes through an adaptive mask.
                            val preview = option.previewRes
                            if (preview == null) {
                                AndroidView(
                                    factory = { ctx ->
                                        android.widget.ImageView(ctx).apply { setImageResource(option.iconRes) }
                                    },
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(22.dp)),
                                )
                            } else {
                                Image(
                                    painter = painterResource(preview),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .scale(1.5f),
                                )
                            }
                            Text(
                                text = stringResource(option.labelRes),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        if (shows(SettingsCategory.LANGUAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.language)) {
            val appLanguageTitle = stringResource(R.string.app_language)
            row(appLanguageTitle, "locale", "translate") {
                val selectedLanguage = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
                    ?: Locale.getDefault().toLanguageTag()
                SettingsRow(
                    icon = SfIcons.Language,
                    title = appLanguageTitle,
                    subtitle = stringResource(languageDisplayNameRes(selectedLanguage)),
                    onClick = onAppLanguage,
                )
            }
        }

        val displayVersion = remember(version) {
            val formatted = version.replace('-', ' ').removePrefix("v").removePrefix("V")
            "v$formatted"
        }
        val triggerUpdateCheck: () -> Unit = {
            if (availableUpdate != null) {
                onOpenUpdateScreen()
            } else if (!checkingForUpdates) {
                checkingForUpdates = true
                updateCheckStatus = "Checking GitHub Releases…"
                scrobbleScope.launch {
                    when (val result = com.music.storm.data.AppUpdateChecker.checkManual()) {
                        is com.music.storm.data.AppUpdateChecker.ManualCheckResult.UpdateFound -> {
                            checkingForUpdates = false
                            updateCheckStatus = "Update available: v${result.info.version}"
                            onOpenUpdateScreen()
                        }
                        is com.music.storm.data.AppUpdateChecker.ManualCheckResult.UpToDate -> {
                            checkingForUpdates = false
                            updateCheckStatus = "You're up to date ($displayVersion)"
                        }
                        is com.music.storm.data.AppUpdateChecker.ManualCheckResult.Failed -> {
                            checkingForUpdates = false
                            updateCheckStatus = result.message
                        }
                    }
                }
            }
        }

        if (shows(SettingsCategory.FUN)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.fun_settings),
        ) {
            row("Lossless Larp", "fake", "lossless", "larp", "24-bit", "flac", "fun") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = "Lossless Larp",
                    subtitle = "yeah bro keep larping for the funsies",
                    trailing = {
                        IosSwitch(
                            checked = fakeLossless,
                            onCheckedChange = AppSettings::setFakeLosslessEnabled,
                        )
                    },
                    onClick = { AppSettings.setFakeLosslessEnabled(!fakeLossless) },
                )
            }
            val melzoActive = theme == ThemeMode.MELZO
            row("Spotify Theme", "melzo", "spotify", "theme", "fun") {
                SettingsRow(
                    icon = SfIcons.Appearance,
                    title = "Spotify Theme",
                    trailing = {
                        IosSwitch(
                            checked = melzoActive,
                            onCheckedChange = { enabled ->
                                AppSettings.setThemeMode(if (enabled) ThemeMode.MELZO else ThemeMode.DARK)
                            },
                        )
                    },
                    onClick = {
                        AppSettings.setThemeMode(if (melzoActive) ThemeMode.DARK else ThemeMode.MELZO)
                    },
                )
            }
            val mochyModulesEnabled by AppSettings.mochyModulesEnabled.collectAsStateWithLifecycle()
            val mochyStyles by com.music.storm.data.mochy.MochyThemeRegistry.styles.collectAsStateWithLifecycle()
            val activeMochyKey by com.music.storm.data.mochy.MochyThemeRegistry.activeStyleKey.collectAsStateWithLifecycle()
            val activeMochyName = mochyStyles.firstOrNull { it.key == activeMochyKey }?.displayName
            row("Mochy Modules Compatibility", "mochy", "module", "modules", "theme", "player", "plugin", "addon", "fun") {
                SettingsRow(
                    icon = SfIcons.Extension,
                    title = "Mochy Modules Compatibility",
                    subtitle = "Enable Mochy-Music player skin modules & Styles importer",
                    trailing = {
                        IosSwitch(
                            checked = mochyModulesEnabled,
                            onCheckedChange = AppSettings::setMochyModulesEnabled,
                        )
                    },
                    onClick = { AppSettings.setMochyModulesEnabled(!mochyModulesEnabled) },
                )
            }
            if (mochyModulesEnabled) {
                row("Mochy Player Themes", "mochy", "theme", "player", "plugin", "addon", "fun") {
                    SettingsRow(
                        icon = SfIcons.Appearance,
                        title = "Mochy Player Themes",
                        value = activeMochyName ?: if (mochyStyles.isEmpty()) "Add" else "${mochyStyles.size}",
                        onClick = { showMochyThemesSheet = true },
                    )
                }
            }
            row("FPS Counter", "fps", "frame", "rate", "hud", "fun") {
                SettingsRow(
                    icon = SfIcons.Tune,
                    title = "FPS Counter",
                    trailing = {
                        IosSwitch(
                            checked = showFpsCounter,
                            onCheckedChange = AppSettings::setShowFpsCounter,
                        )
                    },
                    onClick = { AppSettings.setShowFpsCounter(!showFpsCounter) },
                )
            }
            row("Lyrics Shader", "lyrics", "shader", "apple", "glow", "fun") {
                SettingsRow(
                    icon = SfIcons.Waves,
                    title = "Lyrics Shader",
                    trailing = {
                        IosSwitch(
                            checked = lyricsShaderEnabled,
                            onCheckedChange = AppSettings::setLyricsShaderEnabled,
                        )
                    },
                    onClick = { AppSettings.setLyricsShaderEnabled(!lyricsShaderEnabled) },
                )
            }
            val lyricsShaderBgEnabled by AppSettings.lyricsShaderBackgroundEnabled.collectAsStateWithLifecycle()
            row("Lyrics Shader Background", "lyrics", "shader", "background", "gradient", "fluid", "aurora", "fun") {
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = "Lyrics Shader Background",
                    subtitle = "Ultra-detailed animated fluid gradient mesh behind Lyrics",
                    trailing = {
                        IosSwitch(
                            checked = lyricsShaderBgEnabled,
                            onCheckedChange = AppSettings::setLyricsShaderBackgroundEnabled,
                        )
                    },
                    onClick = { AppSettings.setLyricsShaderBackgroundEnabled(!lyricsShaderBgEnabled) },
                )
            }
            val rocklyFlowEnabled by AppSettings.rocklyFlowEnabled.collectAsStateWithLifecycle()
            row("Rockly Flow (Beta)", "rockly", "flow", "beta", "swirl", "zenith", "apple", "backdrop", "fun") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = "Rockly Flow (Beta)",
                    subtitle = "Apple Music-inspired swirling fluid Now Playing backdrop",
                    trailing = {
                        IosSwitch(
                            checked = rocklyFlowEnabled,
                            onCheckedChange = AppSettings::setRocklyFlowEnabled,
                        )
                    },
                    onClick = { AppSettings.setRocklyFlowEnabled(!rocklyFlowEnabled) },
                )
            }
            row("Beat Particles", "particles", "beat", "visualizer", "player", "fun") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = "Beat Particles",
                    trailing = {
                        IosSwitch(
                            checked = playerBeatParticlesEnabled,
                            onCheckedChange = AppSettings::setPlayerBeatParticlesEnabled,
                        )
                    },
                    onClick = { AppSettings.setPlayerBeatParticlesEnabled(!playerBeatParticlesEnabled) },
                )
            }
            if (playerBeatParticlesEnabled) {
                row("Particle Tuning", "particles", "sensitivity", "amount", "beat", "fun") {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = "Particle Tuning",
                        value = "${(playerBeatParticlesSensitivity * 100f).roundToInt()}% · ${(playerBeatParticlesAmount * 100f).roundToInt()}%",
                        onClick = { showBeatParticlesSheet = true },
                    )
                }
            }
        }

        if (shows(SettingsCategory.DEVELOPER_OPTIONS)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.developer_options),
            footer = "Diagnostic tools and experimental source overrides.",
        ) {
            row("Bypass Sources Output Restriction", "lossless", "output", "dac", "bypass", "source", "developer") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = "Bypass Sources Output Restriction",
                    subtitle = "Allow sources even without a connected lossless-capable output device",
                    trailing = {
                        IosSwitch(
                            checked = bypassSourcesOutput,
                            onCheckedChange = AppSettings::setBypassSourcesOutputRestriction,
                        )
                    },
                    onClick = { AppSettings.setBypassSourcesOutputRestriction(!bypassSourcesOutput) },
                )
            }
            row("Bypass Streaming-Only Restriction", "download", "streaming", "force", "bypass", "source", "developer") {
                SettingsRow(
                    icon = SfIcons.Download,
                    title = "Bypass Streaming-Only Restriction",
                    subtitle = "Force allow downloading from sources marked as streaming-only",
                    trailing = {
                        IosSwitch(
                            checked = bypassStreamingOnly,
                            onCheckedChange = AppSettings::setBypassStreamingOnlyRestriction,
                        )
                    },
                    onClick = { AppSettings.setBypassStreamingOnlyRestriction(!bypassStreamingOnly) },
                )
            }
            if (watchAvailable) {
                row(stringResource(R.string.wear_os_section), "watch", "wear os", "galaxy watch", "pixel watch", "install", "developer") {
                    WearOsSettingsRow(onClick = onWearOs)
                }
            }
        }

        if (shows(SettingsCategory.ABOUT)) SearchableSettingsGroup(search, header = "Software Updates") {
            row("Check for Updates", "update", "github", "upgrade", "version", "beta", "auto", "universal") {
                val updateSubtitle = when {
                    checkingForUpdates -> "Checking GitHub Releases…"
                    availableUpdate != null -> "Storm v${availableUpdate!!.version} is ready to install"
                    updateCheckStatus != null -> updateCheckStatus
                    else -> "Current version: $displayVersion · Tap to check GitHub"
                }
                SettingsRow(
                    icon = SfIcons.Download,
                    title = "Check for Updates",
                    subtitle = updateSubtitle,
                    badge = availableUpdate?.let { "v${it.version}" },
                    onClick = triggerUpdateCheck,
                )
            }
            if (shows(SettingsCategory.ABOUT) || searching) {
                row("Auto-Check for Updates", "update", "auto", "github", "launch", divided = false) {
                    SettingsSubRow(
                        title = "Auto-Check on Launch",
                        subtitle = "Automatically check GitHub Releases for new builds",
                        checked = autoCheckUpdates,
                        onCheckedChange = AppSettings::setAutoCheckUpdates,
                    )
                }
                row("Universal Build by Default", "update", "universal", "apk", "abi", divided = false) {
                    SettingsSubRow(
                        title = "Universal Build by Default",
                        subtitle = "Download and install the universal APK instead of per-ABI splits",
                        checked = preferUniversalUpdate,
                        onCheckedChange = AppSettings::setPreferUniversalUpdate,
                    )
                }
            }
        }

        if (shows(SettingsCategory.ABOUT)) SearchableSettingsGroup(search, header = "Community") {
            row("Storm Discord", "discord", "community", "sneak peeks", "support", "chat") {
                SettingsRow(
                    iconContent = {
                        Box(
                            modifier = Modifier
                                .size(ICON_SIZE)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF5865F2)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_discord_logo),
                                contentDescription = "Storm Discord",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    },
                    title = "Storm Discord",
                    subtitle = "Join the community for sneak peeks, updates & support",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/6PyEWuxvX")),
                            )
                        }
                    },
                )
            }
            row("GitHub Repository", "github", "source", "repo", "stormmusic", "open source") {
                SettingsRow(
                    iconContent = {
                        Box(
                            modifier = Modifier
                                .size(ICON_SIZE)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF24292F)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_github_logo),
                                contentDescription = "GitHub Repository",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    },
                    title = "GitHub Repository",
                    subtitle = "github.com/nimalanrao/StormMusic",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/nimalanrao/StormMusic")),
                            )
                        }
                    },
                )
            }
        }

        if (shows(SettingsCategory.ABOUT)) SearchableSettingsGroup(search, header = "Credits") {
            row("nimalanrao", "github", "credits", "developer") {
                CreditProfileRow(
                    name = "nimalanrao",
                    handle = "github.com/nimalanrao",
                    avatarRes = R.drawable.avatar_nimalanrao,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/nimalanrao")),
                            )
                        }
                    },
                )
            }
            row("Mochy Music", "mochy", "styles", "poster", "github", "credits") {
                CreditProfileRow(
                    name = "Mochy Music",
                    handle = "github.com/realidkroo/Mochy-Music",
                    avatarUrl = "https://github.com/realidkroo.png",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/realidkroo/Mochy-Music")),
                            )
                        }
                    },
                )
            }
            row("BitChord", "bitchord", "base", "decoders", "github", "credits") {
                CreditProfileRow(
                    name = "BitChord",
                    handle = "github.com/kushagrasinghx/BitChord",
                    avatarUrl = "https://github.com/kushagrasinghx.png",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/kushagrasinghx/BitChord")),
                            )
                        }
                    },
                )
            }
            row("Glasmio", "glasmio", "liquid glass", "slider", "github", "credits") {
                CreditProfileRow(
                    name = "Glasmio",
                    handle = "github.com/neoruaa/Glasmio",
                    avatarUrl = "https://github.com/neoruaa.png",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/neoruaa/Glasmio")),
                            )
                        }
                    },
                )
            }
            row("Zenith", "zenith", "liquid glass", "rim", "github", "credits") {
                CreditProfileRow(
                    name = "Zenith",
                    handle = "Taken its Liquid Glass style · github.com/rezapranata089-bit/Zenith",
                    avatarRes = R.drawable.avatar_zenith,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/rezapranata089-bit/Zenith")),
                            )
                        }
                    },
                )
            }
            row("Melzo", "melzo", "spotify", "theme", "redesign", "github", "credits") {
                CreditProfileRow(
                    name = "Melzo",
                    handle = "Spotify redesign theme · github.com/prakha194/Melzo",
                    avatarRes = R.drawable.avatar_melzo,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/prakha194/Melzo")),
                            )
                        }
                    },
                )
            }
            row("LastWave Lyrics", "lastwave", "clashgram", "lyrics", "api", "credits") {
                CreditProfileRow(
                    name = "LastWave Lyrics",
                    handle = "Open-source synced lyrics API · clashgram.org",
                    avatarRes = R.drawable.avatar_lastwave,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://clashgram.org")),
                            )
                        }
                    },
                )
            }
            row("nxfu", "gaurav", "dash", "lossless", "github", "credits") {
                CreditProfileRow(
                    name = "nxfu",
                    handle = "github.com/nxfu",
                    avatarRes = R.drawable.avatar_nxfu,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/nxfu")),
                            )
                        }
                    },
                )
            }
        }

        // Read after every group above has had its turn at the query, which is
        // what makes this an accurate "nothing here" rather than a guess.
        if (searching && !search.anyMatch) {
            MessageState(stringResource(R.string.settings_search_empty, searchQuery))
        }
    }

    if (showChangelogDialog) {
        StormChangelogDialog(
            versionLabel = version,
            onDismiss = { showChangelogDialog = false },
        )
    }

    // Everything in the Cached songs folder goes with it, so say so first.
    if (showCachedLyricsDialog) {
        com.music.storm.ui.components.CachedLyricsDialog(
            onDismiss = { showCachedLyricsDialog = false },
        )
    }

    if (showDnsSheet) {
        com.music.storm.ui.components.DnsSelectorSheet(
            onDismiss = { showDnsSheet = false },
        )
    }

    if (showBeatParticlesSheet) {
        BeatParticlesTuningSheet(
            sensitivity = playerBeatParticlesSensitivity,
            intensity = playerBeatParticlesIntensity,
            amount = playerBeatParticlesAmount,
            sizeScale = playerBeatParticlesSize,
            speedScale = playerBeatParticlesSpeed,
            glowEnabled = playerBeatParticlesGlow,
            onSensitivityChange = AppSettings::setPlayerBeatParticlesSensitivity,
            onIntensityChange = AppSettings::setPlayerBeatParticlesIntensity,
            onAmountChange = AppSettings::setPlayerBeatParticlesAmount,
            onSizeChange = AppSettings::setPlayerBeatParticlesSize,
            onSpeedChange = AppSettings::setPlayerBeatParticlesSpeed,
            onGlowChange = AppSettings::setPlayerBeatParticlesGlowEnabled,
            onReset = {
                AppSettings.setPlayerBeatParticlesSensitivity(1.0f)
                AppSettings.setPlayerBeatParticlesIntensity(1.0f)
                AppSettings.setPlayerBeatParticlesAmount(1.0f)
                AppSettings.setPlayerBeatParticlesSize(1.0f)
                AppSettings.setPlayerBeatParticlesSpeed(1.0f)
                AppSettings.setPlayerBeatParticlesGlowEnabled(true)
            },
            onDismiss = { showBeatParticlesSheet = false },
        )
    }

    val mochyModulesEnabledForSheet by AppSettings.mochyModulesEnabled.collectAsStateWithLifecycle()
    if (showMochyThemesSheet && mochyModulesEnabledForSheet) {
        com.music.storm.ui.player.mochy.AddMochyThemeSheet(
            onImported = { imported ->
                com.music.storm.data.mochy.MochyThemeRegistry.select(imported.key)
            },
            onDismiss = { showMochyThemesSheet = false },
        )
    }

    if (confirmClearSongCache) {
        HoldToConfirmSheet(
            title = stringResource(R.string.clear_song_cache_title),
            description = stringResource(R.string.clear_song_cache_warning),
            holdActionLabel = "Hold to Clear Song Cache",
            icon = SfIcons.DeleteSweep,
            onConfirmed = {
                AudioCache.clear {
                    Toast.makeText(context, context.getString(R.string.song_cache_cleared), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { confirmClearSongCache = false },
        )
    }

    if (confirmClearImageCache) {
        HoldToConfirmSheet(
            title = stringResource(R.string.clear_image_cache),
            description = stringResource(R.string.clear_image_cache_subtitle),
            holdActionLabel = "Hold to Clear Image Cache",
            icon = SfIcons.DeleteSweep,
            onConfirmed = {
                val loader = SingletonImageLoader.get(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                Toast.makeText(context, context.getString(R.string.image_cache_cleared), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { confirmClearImageCache = false },
        )
    }

    if (confirmClearLyricsCache) {
        HoldToConfirmSheet(
            title = stringResource(R.string.clear_lyrics_cache),
            description = stringResource(R.string.clear_lyrics_cache_subtitle),
            holdActionLabel = "Hold to Clear Lyrics Cache",
            icon = SfIcons.DeleteSweep,
            onConfirmed = {
                com.music.storm.data.lyrics.LyricsDiskCache.clearAll()
                Toast.makeText(context, context.getString(R.string.lyrics_cache_cleared), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { confirmClearLyricsCache = false },
        )
    }

    // Deleting also turns Automix off: left on, its next analysis pass would
    // simply download the model again.
    if (confirmDeleteAutomixModel) {
        HoldToConfirmSheet(
            title = stringResource(R.string.automix_model_delete_title),
            description = stringResource(
                R.string.automix_model_delete_warning,
                (AutomixModels.totalBytes / 1_000_000).toInt(),
            ),
            holdActionLabel = "Hold to Delete Model",
            icon = SfIcons.DeleteSweep,
            onConfirmed = {
                AppSettings.setSmartFadeEnabled(false)
                AutomixModels.delete()
            },
            onDismiss = { confirmDeleteAutomixModel = false },
        )
    }

    if (confirmDeleteKaraokeModel) {
        val karaokeMb = (AutomixModels.karaokeModelBytes / 1_000_000).toInt().coerceAtLeast(1)
        HoldToConfirmSheet(
            title = "Delete Karaoke Stem Model?",
            description = "Removes the $karaokeMb MB SCNet 4-stem model and turns Karaoke off until downloaded again.",
            holdActionLabel = "Hold to Delete Model",
            icon = SfIcons.DeleteSweep,
            onConfirmed = {
                AppSettings.setKaraokeFeature(false)
                AutomixModels.deleteKaraoke()
            },
            onDismiss = { confirmDeleteKaraokeModel = false },
        )
    }

    if (confirmDeleteRoformerModel) {
        val rfMb = (AutomixModels.roformerModelBytes / 1_000_000).toInt().coerceAtLeast(1)
        HoldToConfirmSheet(
            title = "Delete BS-RoFormer ONNX Model?",
            description = "Frees $rfMb MB of storage. You can download it again anytime.",
            holdActionLabel = "Hold to Delete Model",
            icon = SfIcons.DeleteSweep,
            onConfirmed = { AutomixModels.deleteRoformer() },
            onDismiss = { confirmDeleteRoformerModel = false },
        )
    }

    // Asked before the picker opens rather than after a file is chosen: the
    // thing being confirmed is that this device's own history is about to be
    // thrown away, and that is true whichever file gets picked.
    if (confirmImport) {
        HoldToConfirmSheet(
            title = stringResource(R.string.import_backup_title),
            description = stringResource(R.string.import_backup_warning),
            holdActionLabel = "Hold to Choose Backup File",
            icon = SfIcons.FileDownload,
            onConfirmed = {
                importPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { confirmImport = false },
        )
    }

    activeMigrationDialog?.let { source ->
        val logoRes = if (source == Backup.MigrationSource.RECHORD) R.drawable.ic_rechord_logo else R.drawable.ic_bitchord_logo
        io.github.neoruaa.glasmio.ui.GlasmioBottomSheet(
            onDismissRequest = { activeMigrationDialog = null },
            skipPartiallyExpanded = true,
            backdrop = io.github.neoruaa.glasmio.glass.LocalBlurBackdrop.current,
            visible = true,
            fitContent = true,
            title = "Migrate from ${source.label}",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(top = 8.dp, bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(logoRes),
                    contentDescription = source.label,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Text(
                    text = "Migrate from ${source.label}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Follow these steps to bring your ${source.label} data into Storm:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "1. Open ${source.label} → Settings → Backup & Restore → Export data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "2. Save the ${source.fileHint} file to your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "3. Tap Select Backup below — Storm shows you an exact breakdown of everything before importing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        if (!Backup.launchExternalApp(context, source)) {
                            Toast.makeText(context, "${source.label} is not installed on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(percent = 50),
                ) {
                    Text("Open ${source.label} App")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { activeMigrationDialog = null }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                pendingMigrationSource = source
                                activeMigrationDialog = null
                                migrationImportPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Select Backup",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }

    val previewToConfirm = pendingMigrationPreview
    val uriToConfirm = pendingMigrationUri
    val sourceToConfirm = pendingMigrationSource
    if (previewToConfirm != null && uriToConfirm != null && sourceToConfirm != null) {
        val logoRes = if (sourceToConfirm == Backup.MigrationSource.RECHORD) R.drawable.ic_rechord_logo else R.drawable.ic_bitchord_logo
        val hours = previewToConfirm.listeningMinutes / 60L
        val mins = previewToConfirm.listeningMinutes % 60L
        val timeLabel = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
        val dateShort = previewToConfirm.exportedAt.take(10).ifBlank { "Unknown date" }
        io.github.neoruaa.glasmio.ui.GlasmioBottomSheet(
            onDismissRequest = {
                if (!migrationImporting) {
                    pendingMigrationPreview = null
                    pendingMigrationUri = null
                }
            },
            skipPartiallyExpanded = true,
            backdrop = io.github.neoruaa.glasmio.glass.LocalBlurBackdrop.current,
            visible = true,
            fitContent = true,
            dismissOnClickOutside = !migrationImporting,
            dismissOnBackPress = !migrationImporting,
            title = "Import from ${previewToConfirm.sourceApp}",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(top = 8.dp, bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(logoRes),
                    contentDescription = previewToConfirm.sourceApp,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Text(
                    text = "Import from ${previewToConfirm.sourceApp}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = buildString {
                        append(previewToConfirm.sourceApp)
                        if (previewToConfirm.versionName.isNotBlank()) append(" v${previewToConfirm.versionName}")
                        append(" · Exported $dateShort")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Toggle 1: Listening history breakdown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
                        .clickable(enabled = previewToConfirm.months > 0 && !migrationImporting) {
                            migrationIncludeListening = !migrationIncludeListening
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Listening History & Replay",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (previewToConfirm.months > 0) {
                                "${context.countOfMonths(previewToConfirm.months)} · ${previewToConfirm.totalPlays} plays · ${previewToConfirm.uniqueTracks} tracks · ${previewToConfirm.uniqueArtists} artists ($timeLabel)"
                            } else {
                                "No listening history in this backup"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IosSwitch(
                        checked = migrationIncludeListening && previewToConfirm.months > 0,
                        enabled = previewToConfirm.months > 0 && !migrationImporting,
                        onCheckedChange = { migrationIncludeListening = it },
                    )
                }
                // Toggle 2: Settings & preferences breakdown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
                        .clickable(enabled = previewToConfirm.settingsCount > 0 && !migrationImporting) {
                            migrationIncludeSettings = !migrationIncludeSettings
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings & Preferences (${previewToConfirm.settingsCount})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val detail = buildString {
                            if (previewToConfirm.categories.isNotEmpty()) {
                                append(previewToConfirm.categories.joinToString(" · "))
                            } else {
                                append("No settings in this backup")
                            }
                            if (previewToConfirm.pinnedPlaylistsCount > 0) {
                                append(" · ${previewToConfirm.pinnedPlaylistsCount} pinned playlists")
                            }
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IosSwitch(
                        checked = migrationIncludeSettings && previewToConfirm.settingsCount > 0,
                        enabled = previewToConfirm.settingsCount > 0 && !migrationImporting,
                        onCheckedChange = { migrationIncludeSettings = it },
                    )
                }
                if (previewToConfirm.skippedSettingsCount > 0) {
                    Text(
                        text = "${previewToConfirm.skippedSettingsCount} incompatible ${previewToConfirm.sourceApp}-only settings will be skipped automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val canConfirm = !migrationImporting && (
                    (migrationIncludeListening && previewToConfirm.months > 0) ||
                        (migrationIncludeSettings && previewToConfirm.settingsCount > 0)
                    )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(enabled = !migrationImporting) {
                                pendingMigrationPreview = null
                                pendingMigrationUri = null
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                if (canConfirm) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            )
                            .clickable(enabled = canConfirm) {
                                migrationImporting = true
                                backupScope.launch {
                                    val result = Backup.importMigrationFrom(
                                        context = context,
                                        source = uriToConfirm,
                                        expected = sourceToConfirm,
                                        includeListening = migrationIncludeListening,
                                        includeSettings = migrationIncludeSettings,
                                    )
                                    migrationImporting = false
                                    pendingMigrationPreview = null
                                    pendingMigrationUri = null
                                    val msg = result.fold(
                                        onSuccess = {
                                            "Migrated ${context.countOfMonths(it.months)} & ${it.settings} settings from ${sourceToConfirm.label}"
                                        },
                                        onFailure = {
                                            context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                                        },
                                    )
                                    if (sourceToConfirm == Backup.MigrationSource.RECHORD) {
                                        reChordMigrationStatus = msg
                                    } else {
                                        bitChordMigrationStatus = msg
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (migrationImporting) "Importing…" else "Confirm & Import",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canConfirm) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showPerformanceWarning) {
        AlertDialog(
            onDismissRequest = { showPerformanceWarning = false },
            title = { Text(stringResource(R.string.high_performance_before_enabling)) },
            text = { Text(stringResource(R.string.high_performance_battery_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceWarning = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        val settingsIntent = intent.takeIf {
                            it.resolveActivity(context.packageManager) != null
                        } ?: Intent(Settings.ACTION_SETTINGS)
                        batterySettingsLauncher.launch(settingsIntent)
                    },
                ) {
                    Text(stringResource(R.string.open_battery_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceWarning = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showPerformanceConfirmation = false },
            title = { Text(stringResource(R.string.enable_high_performance_title)) },
            text = { Text(stringResource(R.string.enable_high_performance_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceConfirmation = false
                        AppSettings.setHighPerformanceMode(true)
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceConfirmation = false }) {
                    Text(stringResource(R.string.not_yet))
                }
            },
        )
    }

    if (showListenBrainzTokenDialog) {
        var tokenInput by remember { mutableStateOf(listenBrainzToken) }
        AlertDialog(
            onDismissRequest = { showListenBrainzTokenDialog = false },
            title = { Text(stringResource(R.string.listenbrainz_token)) },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.api_token)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setListenBrainzToken(tokenInput.trim())
                    showListenBrainzTokenDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showListenBrainzTokenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

}

/** "3 months of listening" — the unit a backup is actually measured in. */
internal fun Context.countOfMonths(months: Int): String = if (months == 0) {
    getString(R.string.no_listening_history)
} else {
    resources.getQuantityString(R.plurals.listening_month_count, months, months)
}

@Composable
private fun AudioQuality.localizedLabel(): String = stringResource(
    when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun DownloadQuality.localizedLabel(): String = stringResource(
    when (this) {
        DownloadQuality.STANDARD -> R.string.standard
        DownloadQuality.HIGH -> R.string.high
        DownloadQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
        ThemeMode.MELZO -> R.string.melzo
    },
)

/**
 * 1:1 Glasmio Liquid Glass 4-point slider (refractive glass lens thumb + discrete haptic snaps).
 */
@Composable
private fun LiquidGlassFourPointSlider(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = labels.size.coerceAtLeast(2)
    val clampedIndex = selectedIndex.coerceIn(0, count - 1)
    var sliderValue by remember(count) { androidx.compose.runtime.mutableFloatStateOf(clampedIndex.toFloat()) }
    LaunchedEffect(clampedIndex) {
        if (sliderValue.roundToInt() != clampedIndex) {
            sliderValue = clampedIndex.toFloat()
        }
    }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }

    Column(modifier = modifier.fillMaxWidth()) {
        GlasmioSlider(
            value = sliderValue,
            onValueChange = { raw ->
                sliderValue = raw
                val snapped = raw.roundToInt().coerceIn(0, count - 1)
                if (snapped != clampedIndex) {
                    onSelect(snapped)
                }
            },
            valueRange = 0f..(count - 1).toFloat(),
            backdrop = sliderBackdrop,
            onValueChangeFinished = {
                val snapped = sliderValue.roundToInt().coerceIn(0, count - 1)
                sliderValue = snapped.toFloat()
                if (snapped != clampedIndex) {
                    onSelect(snapped)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { idx, label ->
                val selected = idx == clampedIndex
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable {
                        sliderValue = idx.toFloat()
                        onSelect(idx)
                    },
                )
            }
        }
    }
}

/**
 * 1:1 Glasmio Liquid Glass continuous slider for Appearance customizations.
 */
@Composable
private fun GlasmioSettingsSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    GlasmioSlider(
        value = value.coerceIn(valueRange),
        onValueChange = onValueChange,
        valueRange = valueRange,
        backdrop = sliderBackdrop,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun CreditProfileRow(
    name: String,
    handle: String,
    @androidx.annotation.DrawableRes avatarRes: Int? = null,
    avatarUrl: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val avatarModifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = CircleShape,
            )
        when {
            avatarRes != null -> Image(
                painter = painterResource(avatarRes),
                contentDescription = name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = avatarModifier,
            )
            !avatarUrl.isNullOrBlank() -> AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = avatarModifier,
            )
            else -> Box(avatarModifier, contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = SfIcons.MusicNote,
                    contentDescription = name,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = SfIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PlayerTheme.localizedLabel(): String = when (this) {
    PlayerTheme.DEFAULT -> stringResource(R.string.player_theme_default)
    PlayerTheme.SIMPLE -> stringResource(R.string.player_theme_simple)
    PlayerTheme.LEGACY -> stringResource(R.string.player_theme_legacy)
    PlayerTheme.POSTER -> stringResource(R.string.player_theme_poster)
    PlayerTheme.MELZO -> "Melzo"
}

@Composable
private fun PlayerTheme.description(): String = when (this) {
    PlayerTheme.DEFAULT -> stringResource(R.string.player_theme_default_subtitle)
    PlayerTheme.SIMPLE -> stringResource(R.string.player_theme_simple_subtitle)
    PlayerTheme.LEGACY -> stringResource(R.string.player_theme_legacy_subtitle)
    PlayerTheme.POSTER -> stringResource(R.string.player_theme_poster_subtitle)
    PlayerTheme.MELZO -> "1:1 Melzo Spotify player with cover gradient, hairline seek bar & inline lyrics"
}

@Composable
private fun PosterBackgroundStyle.localizedLabel(): String = stringResource(
    when (this) {
        PosterBackgroundStyle.COVER_GRADIENT -> R.string.poster_background_cover
        PosterBackgroundStyle.DARK_GRADIENT -> R.string.poster_background_dark
        PosterBackgroundStyle.PURE_BLACK -> R.string.poster_background_black
    },
)

@Composable
private fun AppFont.localizedLabel(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default
        AppFont.LEGACY -> R.string.font_legacy
    },
)

/** The typeface each [AppFont] sets, named under its label. */
@Composable
private fun AppFont.description(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default_subtitle
        AppFont.LEGACY -> R.string.font_legacy_subtitle
    },
)

@Composable
private fun AutomixPerformanceMode.localizedLabel(): String = stringResource(
    when (this) {
        AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient
        AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced
        AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance
    },
)

/**
 * Hands the device's own effect panel this app's audio session.
 *
 * Shared with [EqualizerScreen], which offers the same escape hatch a second
 * time next to the equaliser it might be an alternative to.
 */
internal fun openEqualizer(context: Context, sessionId: Int) {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.no_equalizer), Toast.LENGTH_SHORT).show()
    }
}

/** Above this, the cache limit slider's subtitle warns rather than reassures. */
private const val CACHE_WARNING_MB = 2048

/**
 * Where the cache limit slider's "Unlimited" stop sits: one 512MB step past
 * [AppSettings.MAX_CACHE_LIMIT_BYTES], so the fixed sizes keep their positions.
 */
private const val CACHE_UNLIMITED_STOP_MB = 10 * 1024 + 512

/** "512 MB", "2 GB", "2.5 GB" — whichever reads more naturally at that size. */
private fun formatCacheSize(mb: Int): String {
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

/** Who you're signed in as, straight from YouTube Music's account menu. */
@Composable
internal fun AccountCard(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onClick: (() -> Unit)? = null,
    /** Sits inside a [SettingsGroup] that already supplies the card, so draws none of its own. */
    grouped: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (grouped) {
                    Modifier
                } else {
                    Modifier
                        .padding(horizontal = GROUP_INSET)
                        .clip(GroupShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .then(
                when {
                    signedIn && onClick != null -> Modifier.clickable(onClick = onClick)
                    !signedIn -> Modifier.clickable(onClick = onSignIn)
                    else -> Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account?.thumbnailUrl != null) {
            AsyncImage(
                model = account.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SfIcons.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = account?.name
                    ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = account?.email?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        if (signedIn) R.string.youtube_music_account else R.string.tap_to_sign_in_google,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!signedIn) {
            Spacer(Modifier.width(8.dp))
            Chevron()
        }
    }
}

/**
 * A setting the bit-perfect output bypasses, faded and closed to touch while
 * that output is ready. With the mode on but its DAC unplugged the setting
 * works, and looks it.
 *
 * Only the touches that would change something are taken, so the page still
 * scrolls when a swipe starts on one of these rows: the press and the
 * release (no ripple, no click, no switch flip) and a sideways drag (no
 * slider). A vertical drag is left alone, and the list's scrolling still
 * starts from a press that was taken, so it scrolls as from any other row.
 */
@Composable
private fun BypassedByBitPerfect(bypassed: Boolean, content: @Composable () -> Unit) {
    val alpha by animateFloatAsState(if (bypassed) 0.38f else 1f, label = "bypassed")
    // A Column, not a Box: a row can be several stacked pieces (a title row
    // and its control), and a Box would draw them over one another.
    Column(
        Modifier
            .alpha(alpha)
            .then(
                if (bypassed) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                            var sideways: Boolean? = null
                            var travel = Offset.Zero
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { change ->
                                    when {
                                        change.changedToUpIgnoreConsumed() -> change.consume()
                                        change.positionChanged() -> {
                                            travel += change.positionChange()
                                            if (sideways == null && travel.getDistance() > viewConfiguration.touchSlop / 2) {
                                                sideways = abs(travel.x) > abs(travel.y)
                                            }
                                            if (sideways == true) change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}

@Composable
private fun BitPerfectMode.localizedLabel(): String = stringResource(
    when (this) {
        BitPerfectMode.OFF -> R.string.off
        BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android
        BitPerfectMode.DAP_EXCLUSIVE -> R.string.bit_perfect_mode_dap_exclusive
        BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct
    },
)

/** Whether this phone can use [this] at all, independent of what is plugged in. */
private val BitPerfectMode.isSupported: Boolean
    get() = when (this) {
        BitPerfectMode.OFF -> true
        BitPerfectMode.USB_ANDROID -> Build.VERSION.SDK_INT >= 34
        BitPerfectMode.DAP_EXCLUSIVE -> Build.VERSION.SDK_INT >= 27
        BitPerfectMode.USB_DIRECT -> true
    }

@Composable
private fun BitPerfectMode.description(): String = stringResource(
    when {
        this == BitPerfectMode.USB_ANDROID && !isSupported -> R.string.bit_perfect_requires_android_14
        this == BitPerfectMode.DAP_EXCLUSIVE && !isSupported -> R.string.bit_perfect_requires_android_8_1
        this == BitPerfectMode.OFF -> R.string.bit_perfect_mode_off_subtitle
        this == BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android_subtitle
        this == BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct_subtitle
        else -> R.string.bit_perfect_mode_dap_exclusive_subtitle
    },
)

/**
 * What the exclusive output is doing now, rather than what was asked of it:
 * a mode can be on while the playing track still goes through the mixer.
 */
@Composable
private fun bitPerfectSubtitle(mode: BitPerfectMode, status: BitPerfectOutput.Status): String = when {
    mode == BitPerfectMode.OFF || !mode.isSupported -> mode.description()
    status.active && status.dacLimited -> stringResource(
        R.string.bit_perfect_status_dac_limited,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.active && !status.exact -> stringResource(
        R.string.bit_perfect_status_inexact,
        status.deviceName.orEmpty(),
    )
    status.active -> stringResource(
        R.string.bit_perfect_status_active,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.fallbackReason != null -> stringResource(R.string.bit_perfect_status_unavailable, status.fallbackReason)
    else -> stringResource(R.string.bit_perfect_status_waiting)
}

// ---- Building blocks --------------------------------------------------------

internal val GroupShape = com.kyant.capsule.ContinuousRoundedRectangle(26.dp)
internal val GROUP_INSET = 16.dp
internal val ROW_INSET = 16.dp
internal val ICON_SIZE = 22.dp
internal val ICON_GAP = 14.dp

/** Where a row's text starts — dividers are inset to match, as on iOS. */
internal val TEXT_INSET = ROW_INSET + ICON_SIZE + ICON_GAP

/**
 * What is typed into the field under the Settings title, and whether anything
 * on the screen has answered to it.
 *
 * A blank query matches everything, so the screen with the field untouched is
 * the screen as it was before there was a field. Rows ask [matches] as they
 * are composed; the empty state at the foot of the list reads [anyMatch] after
 * every group has had its turn, which is why this is made fresh on each pass
 * rather than remembered.
 */
private class SettingsSearch(
    query: String,
    /** Drawing one category's page rather than the main one: its top bar names it. */
    val inPage: Boolean = false,
    /** Progressive reveal cap so groups mount one by one instead of all on frame 0. */
    val maxVisibleGroups: Int = Int.MAX_VALUE,
) {
    // Trimmed, because a trailing space is a typo rather than a search for
    // something ending in one — and on a phone keyboard it is one keystroke
    // away from every word typed.
    private val needle = query.trim()

    val isSearching: Boolean get() = needle.isNotEmpty()

    var anyMatch = false
        private set

    var groupCount = 0

    fun matches(vararg keywords: String?): Boolean {
        val hit = needle.isEmpty() ||
            keywords.any { it?.contains(needle, ignoreCase = true) == true }
        if (hit) anyMatch = true
        return hit
    }
}

/** Collects the rows of one group that survived the search. */
private class SettingsGroupScope(
    private val search: SettingsSearch,
    private val header: String?,
) {
    class Entry(val divided: Boolean, val content: @Composable () -> Unit)

    val entries = mutableListOf<Entry>()

    /**
     * One searchable setting. [keywords] is everything somebody might type
     * looking for it: its title at least, plus whatever its subtitle or the
     * controls under it say that the title doesn't — "Spotify", say, for the
     * canvas link that lives under Animated cover art.
     *
     * [divided] is false for the rows drawn as part of the row above them
     * rather than as settings in their own right, so they keep hugging their
     * parent when both survive the filter.
     */
    fun row(
        vararg keywords: String?,
        divided: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // The header counts for every row beneath it: searching "playback"
        // should turn up the playback group entire, not nothing at all.
        if (search.matches(header, *keywords)) entries += Entry(divided, content)
    }
}

/**
 * A [SettingsGroup] whose rows are filtered by the search field, and which
 * takes itself off the screen when none of them are left. Dividers fall
 * between the rows that survived rather than around the gaps left by the ones
 * that didn't, so a filtered card is indistinguishable from a hand-written one.
 *
 * Inline so [content] is not a restartable lambda of its own. It only collects
 * rows into [SettingsGroupScope.entries], and drawing them happens here: as its
 * own recompose scope, a setting it reads — Automix hiding the crossfade
 * slider, say — re-ran it alone, filling a list nothing redrew, and the row
 * only came or went whenever something else recomposed the screen.
 */
@Composable
private inline fun SearchableSettingsGroup(
    search: SettingsSearch,
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    content: @Composable SettingsGroupScope.() -> Unit,
) {
    if (!search.isSearching && search.groupCount >= search.maxVisibleGroups) {
        search.groupCount++
        return
    }
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return
    // Only the very first card on a category sub-page sits directly under the
    // large category heading without repeating its title; every subsequent
    // section keeps its uppercase header and full vertical separation.
    val isFirstInPage = search.inPage && search.groupCount == 0
    search.groupCount++
    val hideHeader = isFirstInPage && header != null
    SettingsGroup(
        header = header.takeUnless { hideHeader },
        footer = footer,
        topSpacing = if (hideHeader) 6.dp else topSpacing,
    ) {
        scope.entries.forEachIndexed { index, entry ->
            when {
                index > 0 && entry.divided -> RowDivider()
                // An undivided row is drawn tight to the top because something
                // it belongs to is usually above it. Filtered down to itself it
                // has nothing to sit under, so it is given that room back.
                index == 0 && !entry.divided -> Spacer(Modifier.height(10.dp))
            }
            CompositionLocalProvider(LocalSubRowStandalone provides entry.divided) {
                entry.content()
            }
        }
    }
}

/**
 * The large heading a Settings page leads with, under the bar's own small one —
 * the main page's "Settings", and every page opened from it.
 */
@Composable
internal fun SettingsPageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
    )
}

/**
 * One inset card of rows, with an uppercase header above and an optional
 * plain-language [footer] below. Rows are separated by [RowDivider].
 */
@Composable
internal fun SettingsGroup(
    header: String? = null,
    footer: String? = null,
    /** Room above the card, where there is no [header] to provide it. */
    topSpacing: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    if (header != null) {
        Text(
            text = header.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET,
                top = 26.dp,
                bottom = 8.dp,
            ),
        )
    } else {
        Spacer(Modifier.height(topSpacing))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = 360f,
                ),
            ),
    ) {
        content()
    }
    if (footer != null) {
        Text(
            text = footer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET + 4.dp,
                top = 8.dp,
            ),
        )
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = TEXT_INSET),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

/**
 * A row's description with what tapping the row does set under it in
 * [actionColor] — for rows whose action is too long to sit on the right.
 */
@Composable
private fun SubtitleWithAction(
    subtitle: String,
    action: String,
    actionColor: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 5,
    )
    Text(
        text = action,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = actionColor,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * The standard row: glyph, title, optional subtitle, and on the right either
 * [trailing] (a switch, say) or the current [value] followed by a chevron.
 *
 * [iconPainter] is for the handful of rows whose glyph is a drawable rather
 * than a Material icon — the Dolby double-D, which is a mark and not something
 * to approximate with the nearest speaker outline. Exactly one of it and [icon]
 * is expected; the painter wins where both are given.
 *
 * [iconContent] takes the glyph's place outright — the account row's avatar —
 * and wins over both.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: String? = null,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconContent != null) {
            iconContent()
        } else if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitleContent != null) {
                subtitleContent()
            } else if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else if (value != null || onClick != null) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Chevron()
        }
    }
}

/**
 * Whether the [SettingsSubRow] being drawn is a row of its own, under a
 * divider or at the top of its card, rather than hanging off the row above.
 * Set per row by [SearchableSettingsGroup], which knows which rows are divided.
 */
private val LocalSubRowStandalone = staticCompositionLocalOf { false }

/**
 * A toggle that reads as part of the option above it rather than a setting
 * of its own: no icon, no divider, and pulled up close against its parent
 * instead of getting the same breathing room a full [SettingsRow] gets.
 *
 * Also drawn as a plain toggle row of its own, under a divider. There it gets
 * the same gap above its title as below it, or the title sits on the line.
 */
@Composable
internal fun SettingsSubRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    indent: Dp = 0.dp,
    titleMaxLines: Int = 1,
    subtitleEndPadding: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(
                start = ROW_INSET + indent,
                end = ROW_INSET,
                top = if (LocalSubRowStandalone.current) 10.dp else 0.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    modifier = Modifier.padding(end = subtitleEndPadding),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Marks the connection whose ceiling is actually in force right now. */
@Composable
internal fun Badge(text: String) {
    Text(
        text = text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun Chevron() {
    Icon(
        SfIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
    )
}

/** A continuous setting: label and current value on one line, iOS Liquid Glass slider beneath. */
@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    subtitle: String? = null,
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    Column(Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        GlasmioSlider(
            value = sliderValue.coerceIn(valueRange),
            onValueChange = { raw ->
                val snapped = if (steps > 0) {
                    val intervals = steps + 1
                    val span = valueRange.endInclusive - valueRange.start
                    val idx = (((raw - valueRange.start) / span) * intervals)
                        .roundToInt()
                        .coerceIn(0, intervals)
                    valueRange.start + (span * idx / intervals)
                } else {
                    raw
                }
                onSliderValue(snapped.coerceIn(valueRange))
            },
            valueRange = valueRange,
            backdrop = sliderBackdrop,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ICON_SIZE + ICON_GAP),
        )
    }
}

/** Destructive / Reset row with smooth multi-second Hold-to-Confirm animation. */
@Composable
internal fun DestructiveRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    HoldToConfirmRow(
        label = label,
        enabled = enabled,
        tint = MaterialTheme.colorScheme.error,
        centered = true,
        minHeight = 52.dp,
        onConfirmed = onClick,
    )
}

/** Liquid Glass model download row with live animated progress bar and MB readout. */
@Composable
private fun ModelDownloadProgressRow(
    icon: ImageVector,
    title: String,
    fraction: Float,
    downloadedBytes: Long,
    totalBytes: Long,
) {
    val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 260f),
        label = "modelDlProgress",
    )
    val dlMb = (downloadedBytes / 1_000_000.0)
    val totMb = (totalBytes / 1_000_000.0).coerceAtLeast(1.0)
    val subtitleText = if (downloadedBytes > 0L) {
        "Downloading · $pct% (${"%.1f".format(dlMb)} / ${"%.0f".format(totMb)} MB)"
    } else {
        "Downloading · $pct% (${"%.0f".format(totMb)} MB)"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ICON_SIZE + ICON_GAP)
                .height(8.dp)
                .clip(Capsule())
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                .border(0.6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f), Capsule()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(Capsule())
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                MaterialTheme.colorScheme.primary,
                            ),
                        ),
                    ),
            )
        }
    }
}

/**
 * iOS 27 Glasmio Liquid Glass segmented control, with sliding refractive lens
 * indicator, elastic press lift, velocity stretch, and full single-line fit
 * for 4+ segment bars.
 */
@Composable
internal fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabled: Set<Int> = emptySet(),
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val glassColors = LocalGlassColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val cellBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    val items = remember(options) { options.mapIndexed { index, label -> index to label } }
    val compact = options.size >= 4
    GlasmioSegmentedControl(
        items = items,
        selected = selectedIndex.takeIf { it in options.indices },
        onSelected = { index ->
            if (index != selectedIndex && index !in disabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(index)
            }
        },
        modifier = modifier.fillMaxWidth(),
        backdrop = cellBackdrop,
        height = 38.dp,
        enabled = enabled,
        disabledIndices = disabled,
        itemContent = { index, isSelected ->
            val label = options.getOrElse(index) { "" }
            val fontSize = if (compact) 11.5.sp else 13.sp
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = fontSize,
                    lineHeight = (fontSize.value + 3f).sp,
                    letterSpacing = if (compact) (-0.25).sp else 0.sp,
                ),
                color = if (isSelected) glassColors.content else glassColors.content.copy(alpha = 0.72f),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = if (compact) 3.dp else 6.dp),
            )
        },
    )
}

// ---- Pages ------------------------------------------------------------------

/**
 * The groups of Settings that are pages of their own, in the order the main
 * page lists them. Account, Listen Together and Audio quality aren't here:
 * they stay on the main page, where they always were.
 */
enum class SettingsCategory(@param:StringRes val title: Int) {
    DOWNLOADS(R.string.downloads),
    PLAYBACK(R.string.playback),
    KARAOKE(R.string.karaoke_setting),
    CONTENT_PREFERENCES(R.string.content_preferences),
    APPEARANCE(R.string.appearance),
    LOCK_SCREEN(R.string.lock_screen),
    LOCAL_MUSIC(R.string.local_music),
    STORAGE(R.string.storage),
    NETWORK(R.string.network),
    YOUR_DATA(R.string.your_data),
    MISCELLANEOUS(R.string.miscellaneous),
    FUN(R.string.fun_settings),
    LANGUAGE(R.string.language),
    DEVELOPER_OPTIONS(R.string.developer_options),
    ABOUT(R.string.about),
    ;

    val icon: ImageVector
        get() = when (this) {
            DOWNLOADS -> SfIcons.Download
            PLAYBACK -> SfIcons.PlayCircle
            KARAOKE -> Icons.Rounded.MicExternalOn
            CONTENT_PREFERENCES -> SfIcons.Video
            APPEARANCE -> SfIcons.Appearance
            LOCK_SCREEN -> SfIcons.Lock
            LOCAL_MUSIC -> SfIcons.LibraryMusic
            STORAGE -> SfIcons.Storage
            NETWORK -> SfIcons.Wifi
            YOUR_DATA -> SfIcons.YourData
            MISCELLANEOUS -> SfIcons.Miscellaneous
            FUN -> SfIcons.AutoAwesome
            LANGUAGE -> SfIcons.Language
            DEVELOPER_OPTIONS -> SfIcons.Tune
            ABOUT -> Icons.Outlined.Info
        }
}

/** The settings whose options are a page of their own — see [SettingsChoicePage]. */
enum class SettingsChoiceKind(@param:StringRes val title: Int) {
    AUDIO_QUALITY_WIFI(R.string.on_wifi),
    AUDIO_QUALITY_CELLULAR(R.string.on_mobile_data),
    DOWNLOAD_QUALITY(R.string.download_quality),
    AUTOMIX_PERFORMANCE(R.string.automix_performance),
    BIT_PERFECT(R.string.bit_perfect_output),
    FONT(R.string.font),
}

/** The main page's list of categories: a glyph and a name each, and a chevron into it. */
@Composable
private fun SettingsCategoryList(onOpen: (SettingsCategory) -> Unit) {
    SettingsGroup {
        SettingsCategory.entries.forEachIndexed { index, category ->
            if (index > 0) RowDivider()
            SettingsRow(
                icon = category.icon,
                title = stringResource(category.title),
                onClick = { onOpen(category) },
            )
        }
    }
}

/**
 * One of [SettingsChoiceKind]'s settings as a page: its options in a card,
 * the one in force ticked, and what the choice is about in the footer. A pick
 * is saved at once and [onChosen] then leaves the page, as the drawer this
 * replaces closed on one.
 */
@Composable
fun SettingsChoicePage(
    choice: SettingsChoiceKind,
    onChosen: () -> Unit,
    /** Asks before a bit-perfect mode is turned on — see [SettingsScreen]. */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /** Currently playing track, shown live inside the Appearance preview card. */
    currentSong: Song? = null,
    /** Opens the full-screen Software Update screen when an update is available. */
    onOpenUpdateScreen: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        SettingsPageTitle(stringResource(choice.title))
        when (choice) {
            SettingsChoiceKind.AUDIO_QUALITY_WIFI, SettingsChoiceKind.AUDIO_QUALITY_CELLULAR -> {
                val wifi = choice == SettingsChoiceKind.AUDIO_QUALITY_WIFI
                val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
                val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
                ChoiceGroup(
                    // Best first — the option most people want shouldn't be last.
                    options = AudioQuality.entries.reversed(),
                    selected = if (wifi) wifiQuality else cellularQuality,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_hourly, it.detail, it.hourly) },
                    footer = stringResource(
                        R.string.audio_quality_connection,
                        stringResource(if (wifi) R.string.wifi else R.string.mobile_data).lowercase(Locale.getDefault()),
                    ),
                ) { quality ->
                    // Writes the one ceiling being edited and nothing else —
                    // which sources a rung consults is read per stream off the
                    // connection in force; see [AudioQuality.permits].
                    if (wifi) AppSettings.setAudioQualityWifi(quality) else AppSettings.setAudioQualityCellular(quality)
                    onChosen()
                }
            }

            // Priced per track rather than per hour, unlike the streaming
            // ceilings: a stream is paid for again on every replay, a download
            // once. Same list, different question.
            SettingsChoiceKind.DOWNLOAD_QUALITY -> {
                val selected by AppSettings.downloadQuality.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = DownloadQuality.entries.reversed(),
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_per_track, it.detail, it.perTrack) },
                    footer = stringResource(R.string.download_quality_dialog_subtitle),
                ) { quality ->
                    AppSettings.setDownloadQuality(quality)
                    onChosen()
                }
            }

            SettingsChoiceKind.AUTOMIX_PERFORMANCE -> {
                val selected by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AutomixPerformanceMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = {
                        stringResource(
                            when (it) {
                                AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient_subtitle
                                AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced_subtitle
                                AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance_subtitle
                            },
                        )
                    },
                    footer = stringResource(R.string.automix_performance_warning),
                ) { mode ->
                    AppSettings.setAutomixPerformanceMode(mode)
                    onChosen()
                }
            }

            SettingsChoiceKind.BIT_PERFECT -> {
                val selected by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = BitPerfectMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.bit_perfect_sheet_warning),
                    enabled = { it.isSupported },
                ) { mode ->
                    onChosen()
                    // Leaving the mode needs no warning; entering it hands
                    // volume to the DAC, at full scale.
                    if (mode == BitPerfectMode.OFF) AppSettings.setBitPerfectMode(mode) else onConfirmBitPerfect(mode)
                }
            }

            SettingsChoiceKind.FONT -> {
                val selected by AppSettings.appFont.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AppFont.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.font_footer),
                ) { font ->
                    AppSettings.setAppFont(font)
                    onChosen()
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

/**
 * A card of options, one of them ticked: the body of every choice page. A
 * label and a dimmer line under it per option; [enabled] greys out the ones
 * this device can't take.
 */
@Composable
internal fun <T> ChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    footer: String?,
    detail: (@Composable (T) -> String)? = null,
    enabled: (T) -> Boolean = { true },
    /** Set where the card is one of several on its page rather than the whole of it. */
    header: String? = null,
    onSelect: (T) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    // Every page it is the body of leads with its large heading — see
    // [SettingsPageTitle], whose own bottom padding is all the room it needs.
    SettingsGroup(header = header, footer = footer, topSpacing = 0.dp) {
        options.forEachIndexed { index, option ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = ROW_INSET),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            val available = enabled(option)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = available) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                    .alpha(if (available) 1f else 0.45f)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    detail?.let {
                        Text(
                            text = it(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (option == selected) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        SfIcons.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StormChangelogDialog(
    versionLabel: String,
    onDismiss: () -> Unit,
) {
    val entries = remember {
        listOf(
            "YouTube Streaming & Stability" to listOf(
                "Upgraded InnerTubeX YouTube stream extractor to v0.14.0 to restore reliable YouTube song & video streaming.",
                "Fixed crashes when using the Glasmio Liquid Glass engine, Zenith rim shaders, or dynamic blur effects across dialogs, sheets, and older GPU drivers.",
            ),
            "Melzo 1:1 Redesign & Player Theme" to listOf(
                "Added 1:1 Melzo Home (sticky header, filter pills, 2-column shortcuts, carousels), Explore (Browse all vibrant tilted-cover grid), and Library (list/grid toggle & inline search).",
                "Added the new 1:1 Melzo Music Player theme with cover-tinted gradient, hairline seek bar, white play disc, animated green check, and inline lyrics card.",
            ),
            "Player Editor & Fun Mode" to listOf(
                "Removed the drag-to-move coordinates banner in the Player Editor and replaced it with thin low-opacity alignment guide lines directly on the player preview.",
                "Moved all Mochy-Music player theme modules compatibility and importer controls under Fun Mode.",
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "What's New",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Storm $versionLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                entries.forEach { (sectionTitle, bullets) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        bullets.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun StormDiscordCard(
    onJoin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = GROUP_INSET, end = GROUP_INSET, bottom = 12.dp)
            .clip(GroupShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF5865F2), Color(0xFF404EED)),
                ),
            )
            .clickable(onClick = onJoin)
            .padding(horizontal = ROW_INSET, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(ContinuousRoundedRectangle(12.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_discord_logo),
                    contentDescription = "Storm Discord",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Join Storm Discord",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Sneak peeks, beta updates, polls & community",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 2,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SfIcons.Close,
                    contentDescription = "Dismiss",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/** Custom 3:4 portrait box icon for the 3:4 Cover Art appearance setting. */
private val AspectRatio34Icon: ImageVector by lazy {
    ImageVector.Builder(
        name = "AspectRatio34",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // 3:4 portrait frame (width 14, height 18.6 -> 3:4 ratio), centered at (12, 12)
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M7,2.5 H17 A2,2 0 0 1 19,4.5 V19.5 A2,2 0 0 1 17,21.5 H7 A2,2 0 0 1 5,19.5 V4.5 A2,2 0 0 1 7,2.5 Z",
            ).toNodes(),
            fill = null,
            stroke = androidx.compose.ui.graphics.SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        // Small inner corner brackets representing 3:4 framing
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M8.5,8.5 V6.5 H10.5 M15.5,15.5 V17.5 H13.5",
            ).toNodes(),
            fill = null,
            stroke = androidx.compose.ui.graphics.SolidColor(Color.White),
            strokeLineWidth = 1.6f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
    }.build()
}

@Composable
private fun BeatParticlesTuningSheet(
    sensitivity: Float,
    intensity: Float,
    amount: Float,
    sizeScale: Float,
    speedScale: Float,
    glowEnabled: Boolean,
    onSensitivityChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onAmountChange: (Float) -> Unit,
    onSizeChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onGlowChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val sliderBackdrop = io.github.neoruaa.glasmio.glass.LocalGlassBackdrop.current

    io.github.neoruaa.glasmio.ui.GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        fitContent = true,
        alwaysGlass = true,
        title = "Beat Particles",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Beat Particles",
                    style = MaterialTheme.typography.titleLarge,
                    color = onSurface,
                )
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onGlowChange(!glowEnabled) }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Glow Effect", style = MaterialTheme.typography.bodyLarge, color = onSurface)
                    Text(
                        "Soft outer bokeh halo around particles",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
                IosSwitch(
                    checked = glowEnabled,
                    onCheckedChange = onGlowChange,
                )
            }

            @Composable
            fun tuningSlider(
                label: String,
                value: Float,
                range: ClosedFloatingPointRange<Float>,
                onChange: (Float) -> Unit,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = onSurface)
                        Text("${(value * 100f).roundToInt()}%", style = MaterialTheme.typography.bodyLarge, color = muted)
                    }
                    io.github.neoruaa.glasmio.ui.GlasmioSlider(
                        value = value,
                        onValueChange = onChange,
                        valueRange = range,
                        backdrop = sliderBackdrop,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            tuningSlider("Beat Intensity", intensity, 0.2f..2.5f, onIntensityChange)
            tuningSlider("Beat Sensitivity", sensitivity, 0.3f..2.5f, onSensitivityChange)
            tuningSlider("Amount", amount, 0.25f..2.0f, onAmountChange)
            tuningSlider("Particle Size", sizeScale, 0.5f..2.0f, onSizeChange)
            tuningSlider("Speed", speedScale, 0.3f..2.5f, onSpeedChange)
        }
    }
}
