package com.music.storm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.halilibo.richtext.markdown.Markdown
import com.halilibo.richtext.ui.RichTextStyle
import com.halilibo.richtext.ui.material3.RichText
import com.kyant.capsule.ContinuousRoundedRectangle
import com.music.storm.R
import com.music.storm.data.AppUpdateChecker
import com.music.storm.ui.theme.AccentRed
import dev.chrisbanes.haze.HazeState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Glasmio iOS 27 alert metrics: 34dp continuous corners, 44pt rows. */
internal val ALERT_WIDTH = 270.dp
internal val ALERT_CORNER = 34.dp
internal val ALERT_SHAPE = ContinuousRoundedRectangle(ALERT_CORNER)
internal val ACTION_HEIGHT = 44.dp

internal val SCRIM_COLOR = Color.Black.copy(alpha = 0.28f)

/**
 * Full-screen Software Update experience with an animated atmospheric mesh background,
 * universal APK release badge, frosted release notes card, live download progress,
 * and automatic installer handoff once download finishes.
 */
@Composable
fun UpdateAvailableDialog(
    version: String,
    notes: String?,
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleasePage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val updateInfo by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Automatically open the Android installer as soon as the Universal APK finishes verifying
    LaunchedEffect(state) {
        if (state is AppUpdateChecker.DownloadState.Ready) {
            onInstall()
        }
    }

    // Subtle slow-drifting ambient glow background
    val infinite = rememberInfiniteTransition(label = "updateBg")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "updateOrbDrift",
    )

    val bgBase = if (isDark) Color(0xFF07080D) else Color(0xFFF3F4FA)
    val fgPrimary = if (isDark) Color.White else Color(0xFF0E0F14)
    val fgSecondary = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF3A3C48)
    val cardFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            ),
    ) {
        // Atmospheric multi-orb gradient backdrop
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orb1 = Offset(w * (0.22f + 0.08f * cos(drift)), h * (0.18f + 0.05f * sin(drift)))
            val orb2 = Offset(w * (0.82f + 0.07f * sin(drift * 0.8f)), h * (0.34f + 0.06f * cos(drift)))
            val orb3 = Offset(w * (0.48f + 0.10f * cos(drift * 0.6f)), h * (0.82f + 0.05f * sin(drift)))

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        AccentRed.copy(alpha = if (isDark) 0.34f else 0.18f),
                        Color.Transparent,
                    ),
                    center = orb1,
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = orb1,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF4F46E5).copy(alpha = if (isDark) 0.30f else 0.16f),
                        Color.Transparent,
                    ),
                    center = orb2,
                    radius = w * 0.9f,
                ),
                radius = w * 0.9f,
                center = orb2,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.22f else 0.14f),
                        Color.Transparent,
                    ),
                    center = orb3,
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = orb3,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 12.dp, bottom = navBottom + 20.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(cardFill)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.later),
                        tint = fgPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Hero glowing Storm Update emblem
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(ContinuousRoundedRectangle(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(AccentRed, Color(0xFF7C3AED)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), ContinuousRoundedRectangle(24.dp)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.software_update),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.W800,
                ),
                color = fgPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            // Version & Universal APK pill badge
            val sizeLabel = updateInfo?.apkSize?.takeIf { it > 0L }?.let { bytes ->
                val mb = bytes / (1024f * 1024f)
                " · %.1f MB".format(mb)
            }.orEmpty()
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cardFill)
                    .border(1.dp, cardBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Storm v$version · Universal$sizeLabel",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = fgPrimary,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = when (state) {
                    is AppUpdateChecker.DownloadState.Downloading ->
                        stringResource(R.string.update_downloading_body, version)
                    is AppUpdateChecker.DownloadState.Ready ->
                        stringResource(R.string.update_ready_body, version)
                    is AppUpdateChecker.DownloadState.Failed ->
                        stringResource(R.string.update_failed_body, version)
                    else ->
                        stringResource(R.string.update_available_body, version)
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = fgSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))

            // Frosted release notes card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(26.dp))
                    .background(cardFill)
                    .border(1.dp, cardBorder, ContinuousRoundedRectangle(26.dp))
                    .padding(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.whats_new).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.W700,
                            letterSpacing = 0.8.sp,
                        ),
                        color = fgSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    val displayNotes = notes?.takeIf { it.isNotBlank() }
                        ?: "A new Universal build of Storm is ready to download and install from GitHub Releases."
                    CompositionLocalProvider(LocalContentColor provides fgPrimary) {
                        RichText(style = RichTextStyle.Default) {
                            Markdown(displayNotes)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Progress or failure status card
            val downloading = state as? AppUpdateChecker.DownloadState.Downloading
            if (downloading != null) {
                val smoothProgress by animateFloatAsState(
                    targetValue = downloading.fraction.coerceIn(0f, 1f),
                    animationSpec = tween(180),
                    label = "updateDownloadProgress",
                )
                val pct = (smoothProgress * 100f).roundToInt()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Downloading Universal APK…",
                            style = MaterialTheme.typography.labelMedium,
                            color = fgSecondary,
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                            color = fgPrimary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(fgPrimary.copy(alpha = 0.14f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(smoothProgress.coerceAtLeast(0.03f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(AccentRed, Color(0xFF7C3AED)))),
                        )
                    }
                }
            } else if (state is AppUpdateChecker.DownloadState.Failed) {
                Text(
                    text = (state as AppUpdateChecker.DownloadState.Failed).message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            // Primary pill action button
            val primaryLabel = when (state) {
                is AppUpdateChecker.DownloadState.Downloading -> stringResource(R.string.cancel)
                is AppUpdateChecker.DownloadState.Ready -> stringResource(R.string.install_now)
                is AppUpdateChecker.DownloadState.Failed -> stringResource(R.string.try_again)
                else -> stringResource(R.string.download_now)
            }
            val primaryIcon = when (state) {
                is AppUpdateChecker.DownloadState.Downloading -> Icons.Rounded.Close
                is AppUpdateChecker.DownloadState.Ready -> Icons.Rounded.InstallMobile
                is AppUpdateChecker.DownloadState.Failed -> Icons.Rounded.Refresh
                else -> Icons.Rounded.Download
            }
            val primaryAction = when (state) {
                is AppUpdateChecker.DownloadState.Downloading -> onCancelDownload
                is AppUpdateChecker.DownloadState.Ready -> onInstall
                else -> onDownload
            }
            val primaryBg = if (state is AppUpdateChecker.DownloadState.Downloading) {
                cardFill
            } else {
                fgPrimary
            }
            val primaryFg = if (state is AppUpdateChecker.DownloadState.Downloading) {
                fgPrimary
            } else {
                if (isDark) Color.Black else Color.White
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(primaryBg)
                    .then(
                        if (state is AppUpdateChecker.DownloadState.Downloading) {
                            Modifier.border(1.dp, cardBorder, CircleShape)
                        } else Modifier,
                    )
                    .clickable(onClick = primaryAction),
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    tint = primaryFg,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W700,
                    ),
                    color = primaryFg,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Secondary row: Later or Open on GitHub
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClick = if (state is AppUpdateChecker.DownloadState.Failed) onOpenReleasePage else onDismiss,
                    ),
            ) {
                if (state is AppUpdateChecker.DownloadState.Failed) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = fgSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = if (state is AppUpdateChecker.DownloadState.Failed) {
                        stringResource(R.string.open_releases_page)
                    } else {
                        stringResource(R.string.remind_me_later)
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = fgSecondary,
                )
            }
        }
    }
}

@Composable
internal fun AlertAction(
    label: String,
    emphasised: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_HEIGHT)
            .background(
                if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f) else Color.Transparent,
            )
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interactionSource,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = if (emphasised) FontWeight.W600 else FontWeight.W400,
            ),
            color = (if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                .copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

@Composable
internal fun AlertRule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
    )
}
