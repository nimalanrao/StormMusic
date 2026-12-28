package com.music.storm.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.storm.R
import com.music.storm.data.settings.AppSettings
import com.music.storm.data.settings.LiquidGlassMode
import com.music.storm.data.stats.Backup
import com.music.storm.sharedui.resources.Res
import com.music.storm.sharedui.resources.ic_google_g
import com.music.storm.sharedui.resources.ic_logo
import com.music.storm.ui.icons.StormIcons
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

/**
 * Clean, Apple-inspired first-run setup flow:
 * 1. Welcome & profile name
 * 2. YouTube Music account (skipped if already signed in)
 * 3. Discord Rich Presence login (optional)
 * 4. Migrate from BitChord (step-by-step export/import using BitChord's logo, also available later in Backup & Restore)
 *
 * Uses pure solid surfaces with zero gradients or decorative clutter.
 */
@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    discordConnected: Boolean,
    initialName: String,
    onNameChosen: (String) -> Unit,
    onSignIn: () -> Unit,
    onSignInDiscord: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val colors = remember(dark) { setupPalette(dark) }
    val steps = remember(signedIn) {
        buildList {
            add(PAGE_NAME)
            add(PAGE_DEVICE_TIER)
            if (!signedIn) add(PAGE_YOUTUBE)
            add(PAGE_DISCORD)
            add(PAGE_BITCHORD)
        }
    }
    var page by rememberSaveable { mutableIntStateOf(PAGE_NAME) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    // 0 = High-End (Glasmio Liquid Glass), 1 = Low-End (BitChord Blur), 2 = Performance Mode (No Glass / Solid Grey)
    var deviceTier by rememberSaveable { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMigrationSource by remember { mutableStateOf(Backup.MigrationSource.BITCHORD) }
    var pendingBackupUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingBackupPreview by remember { mutableStateOf<Backup.Preview?>(null) }
    var includeListening by remember { mutableStateOf(true) }
    var includeSettings by remember { mutableStateOf(true) }
    var migrationSuccess by remember { mutableStateOf<String?>(null) }
    var migrationError by remember { mutableStateOf<String?>(null) }
    var migrating by remember { mutableStateOf(false) }

    val migrationPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        migrating = true
        migrationError = null
        scope.launch {
            Backup.inspectFrom(context, uri, expected = selectedMigrationSource).fold(
                onSuccess = { preview ->
                    migrating = false
                    pendingBackupUri = uri
                    pendingBackupPreview = preview
                    includeListening = preview.months > 0
                    includeSettings = preview.settingsCount > 0
                },
                onFailure = { err ->
                    migrating = false
                    pendingBackupUri = null
                    pendingBackupPreview = null
                    migrationError = err.message ?: "Couldn't read that ${selectedMigrationSource.label} backup."
                },
            )
        }
    }

    val currentIndex = steps.indexOf(page).coerceAtLeast(0)
    fun goNext() {
        val next = steps.getOrNull(currentIndex + 1)
        if (next != null) page = next else onFinish()
    }
    fun goBack() {
        val prev = steps.getOrNull(currentIndex - 1)
        if (prev != null) page = prev
    }

    BackHandler(enabled = currentIndex > 0) { goBack() }

    // Advance automatically when Google sign-in succeeds from the YouTube step.
    LaunchedEffect(signedIn, page) {
        if (signedIn && page == PAGE_YOUTUBE) {
            page = PAGE_DISCORD
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal top navigation bar: Back chevron on left, quiet step indicator on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (currentIndex > 0) {
                    SetupBackButton(colors = colors, onClick = ::goBack)
                } else {
                    Spacer(Modifier.size(36.dp))
                }
                StepDots(count = steps.size, active = currentIndex, colors = colors)
                Spacer(Modifier.size(36.dp))
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slide = tween<IntOffset>(360)
                    (slideInHorizontally(slide) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(260, 70)))
                        .togetherWith(
                            slideOutHorizontally(slide) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180)),
                        )
                },
                label = "setupPage",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { shown ->
                SetupPageColumn {
                    when (shown) {
                        PAGE_NAME -> NameStep(
                            colors = colors,
                            name = name,
                            onNameChange = { name = it.take(NAME_LIMIT) },
                            onNext = next@{
                                val chosen = name.trim()
                                if (chosen.isEmpty()) return@next
                                focusManager.clearFocus()
                                onNameChosen(chosen)
                                goNext()
                            },
                        )

                        PAGE_DEVICE_TIER -> DevicePerformanceStep(
                            colors = colors,
                            selectedTier = deviceTier,
                            onSelect = { tier ->
                                deviceTier = tier
                                when (tier) {
                                    0 -> {
                                        // High-end profile: full Glasmio Liquid Glass + progressive blur.
                                        AppSettings.setLiquidGlass(true)
                                        AppSettings.setLiquidGlassMode(LiquidGlassMode.ADVANCED)
                                        AppSettings.setProgressiveBlur(true)
                                        AppSettings.setReduceDynamicBlur(false)
                                    }
                                    1 -> {
                                        // Low-end profile: 1:1 BitChord lightweight Haze blur effects
                                        // without heavy Glasmio AGSL Liquid Glass refraction shaders.
                                        AppSettings.setLiquidGlass(false)
                                        AppSettings.setLiquidGlassMode(LiquidGlassMode.LEGACY)
                                        AppSettings.setProgressiveBlur(false)
                                        AppSettings.setReduceDynamicBlur(false)
                                    }
                                    else -> {
                                        // Performance Mode: disables Liquid Glass & all live blurs,
                                        // using solid grey surfaces and simple animations.
                                        AppSettings.setLiquidGlass(false)
                                        AppSettings.setLiquidGlassMode(LiquidGlassMode.LEGACY)
                                        AppSettings.setProgressiveBlur(false)
                                        AppSettings.setReduceDynamicBlur(true)
                                    }
                                }
                            },
                            onContinue = ::goNext,
                        )

                        PAGE_YOUTUBE -> YouTubeStep(
                            colors = colors,
                            onSignIn = onSignIn,
                            onSkip = ::goNext,
                        )

                        PAGE_DISCORD -> DiscordStep(
                            colors = colors,
                            connected = discordConnected,
                            onSignInDiscord = onSignInDiscord,
                            onContinue = ::goNext,
                        )

                        else -> MigrationOnboardingStep(
                            colors = colors,
                            source = selectedMigrationSource,
                            onSelectSource = {
                                selectedMigrationSource = it
                                pendingBackupUri = null
                                pendingBackupPreview = null
                                migrationError = null
                            },
                            preview = pendingBackupPreview,
                            includeListening = includeListening,
                            includeSettings = includeSettings,
                            onToggleListening = { includeListening = it },
                            onToggleSettings = { includeSettings = it },
                            migrating = migrating,
                            successMessage = migrationSuccess,
                            errorMessage = migrationError,
                            onOpenSourceApp = {
                                if (!Backup.launchExternalApp(context, selectedMigrationSource)) {
                                    migrationError = "${selectedMigrationSource.label} isn't installed on this device."
                                }
                            },
                            onPickBackup = { migrationPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                            onConfirmImport = {
                                val uri = pendingBackupUri ?: return@MigrationOnboardingStep
                                migrating = true
                                migrationError = null
                                scope.launch {
                                    Backup.importMigrationFrom(
                                        context = context,
                                        source = uri,
                                        expected = selectedMigrationSource,
                                        includeListening = includeListening,
                                        includeSettings = includeSettings,
                                        preserveOnboarding = true,
                                    ).fold(
                                        onSuccess = { summary ->
                                            migrating = false
                                            pendingBackupPreview = null
                                            pendingBackupUri = null
                                            val monthsLabel = if (summary.months == 1) "1 month" else "${summary.months} months"
                                            migrationSuccess = "Imported $monthsLabel of listening and ${summary.settings} settings from ${selectedMigrationSource.label}."
                                        },
                                        onFailure = { err ->
                                            migrating = false
                                            migrationError = err.message ?: "Couldn't import that backup."
                                        },
                                    )
                                }
                            },
                            onCancelPreview = {
                                pendingBackupPreview = null
                                pendingBackupUri = null
                            },
                            onFinish = onFinish,
                        )
                    }
                }
            }
        }
    }
}

private data class SetupPalette(
    val dark: Boolean,
    val background: Color,
    val card: Color,
    val field: Color,
    val hairline: Color,
    val title: Color,
    val body: Color,
    val muted: Color,
    val primaryBg: Color,
    val primaryFg: Color,
    val secondaryBg: Color,
    val secondaryFg: Color,
    val positive: Color,
    val negative: Color,
)

private fun setupPalette(dark: Boolean): SetupPalette = if (dark) {
    SetupPalette(
        dark = true,
        background = Color(0xFF000000),
        card = Color(0xFF1C1C1E),
        field = Color(0xFF1C1C1E),
        hairline = Color.White.copy(alpha = 0.08f),
        title = Color.White,
        body = Color(0xFFAEAEB2),
        muted = Color(0xFF8E8E93),
        primaryBg = Color.White,
        primaryFg = Color.Black,
        secondaryBg = Color(0xFF1C1C1E),
        secondaryFg = Color.White,
        positive = Color(0xFF30D158),
        negative = Color(0xFFFF453A),
    )
} else {
    SetupPalette(
        dark = false,
        background = Color(0xFFFFFFFF),
        card = Color(0xFFF2F2F7),
        field = Color(0xFFF2F2F7),
        hairline = Color.Black.copy(alpha = 0.08f),
        title = Color(0xFF000000),
        body = Color(0xFF48484A),
        muted = Color(0xFF8E8E93),
        primaryBg = Color(0xFF000000),
        primaryFg = Color.White,
        secondaryBg = Color(0xFFF2F2F7),
        secondaryFg = Color(0xFF000000),
        positive = Color(0xFF34C759),
        negative = Color(0xFFFF3B30),
    )
}

@Composable
private fun SetupPageColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp),
            content = content,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.NameStep(
    colors: SetupPalette,
    name: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
) {
    val keyboardUp = WindowInsets.isImeVisible
    AnimatedVisibility(
        visible = !keyboardUp,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column {
            Spacer(Modifier.height(24.dp))
            Image(
                painter = painterResource(Res.drawable.ic_logo),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.title),
                modifier = Modifier.size(width = 44.dp, height = 28.dp),
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    SetupTitle(text = stringResource(R.string.onboarding_title), colors = colors)
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.onboarding_name_prompt),
        style = MaterialTheme.typography.bodyLarge,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = colors.body,
    )

    Spacer(Modifier.weight(1f))

    SetupTextField(
        value = name,
        onValueChange = onNameChange,
        onDone = onNext,
        colors = colors,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.onboarding_name_footer),
        style = MaterialTheme.typography.bodySmall,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = colors.muted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

    Spacer(Modifier.height(24.dp))
    SetupButton(
        label = stringResource(R.string.onboarding_next),
        onClick = onNext,
        primary = true,
        enabled = name.isNotBlank(),
        colors = colors,
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.YouTubeStep(
    colors: SetupPalette,
    onSignIn: () -> Unit,
    onSkip: () -> Unit,
) {
    Spacer(Modifier.height(24.dp))
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.ic_google_g),
            contentDescription = null,
            modifier = Modifier.size(26.dp),
        )
    }
    Spacer(Modifier.height(20.dp))
    SetupTitle(text = stringResource(R.string.onboarding_connect_title), colors = colors)
    Spacer(Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.onboarding_connect_body),
        style = MaterialTheme.typography.bodyLarge,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        color = colors.body,
    )

    Spacer(Modifier.weight(1f))

    SetupButton(
        label = stringResource(R.string.onboarding_sign_in_google),
        onClick = onSignIn,
        primary = true,
        colors = colors,
        leading = {
            Image(
                painter = painterResource(Res.drawable.ic_google_g),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
    )
    Spacer(Modifier.height(10.dp))
    SetupButton(
        label = stringResource(R.string.onboarding_skip_sign_in),
        onClick = onSkip,
        primary = false,
        colors = colors,
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.DiscordStep(
    colors: SetupPalette,
    connected: Boolean,
    onSignInDiscord: () -> Unit,
    onContinue: () -> Unit,
) {
    Spacer(Modifier.height(24.dp))
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF5865F2)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = androidPainterResource(R.drawable.ic_discord_logo),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
    Spacer(Modifier.height(20.dp))
    SetupTitle(text = "Discord", colors = colors)
    Spacer(Modifier.height(10.dp))
    Text(
        text = "Share what you're listening to on your Discord profile with live album art and playback status.",
        style = MaterialTheme.typography.bodyLarge,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        color = colors.body,
    )

    if (connected) {
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.card)
                .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.positive),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Discord connected and Rich Presence enabled.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.title,
                fontWeight = FontWeight.Medium,
            )
        }
    }

    Spacer(Modifier.weight(1f))

    if (connected) {
        SetupButton(
            label = stringResource(R.string.onboarding_next),
            onClick = onContinue,
            primary = true,
            colors = colors,
        )
    } else {
        SetupButton(
            label = "Sign in to Discord",
            onClick = onSignInDiscord,
            primary = true,
            colors = colors,
            leading = {
                Icon(
                    painter = androidPainterResource(R.drawable.ic_discord_logo),
                    contentDescription = null,
                    tint = colors.primaryFg,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        Spacer(Modifier.height(10.dp))
        SetupButton(
            label = "Not Now",
            onClick = onContinue,
            primary = false,
            colors = colors,
        )
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.MigrationOnboardingStep(
    colors: SetupPalette,
    source: Backup.MigrationSource,
    onSelectSource: (Backup.MigrationSource) -> Unit,
    preview: Backup.Preview?,
    includeListening: Boolean,
    includeSettings: Boolean,
    onToggleListening: (Boolean) -> Unit,
    onToggleSettings: (Boolean) -> Unit,
    migrating: Boolean,
    successMessage: String?,
    errorMessage: String?,
    onOpenSourceApp: () -> Unit,
    onPickBackup: () -> Unit,
    onConfirmImport: () -> Unit,
    onCancelPreview: () -> Unit,
    onFinish: () -> Unit,
) {
    val logoRes = if (source == Backup.MigrationSource.RECHORD) R.drawable.ic_rechord_logo else R.drawable.ic_bitchord_logo
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(16.dp))
        // Clean Apple-style switcher between BitChord and ReChord
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.card)
                .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Backup.MigrationSource.entries.forEach { option ->
                val active = option == source
                val iconRes = if (option == Backup.MigrationSource.RECHORD) R.drawable.ic_rechord_logo else R.drawable.ic_bitchord_logo
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) colors.primaryBg else Color.Transparent)
                        .clickable { onSelectSource(option) }
                        .padding(vertical = 9.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Image(
                        painter = androidPainterResource(iconRes),
                        contentDescription = option.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) colors.primaryFg else colors.title,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(
                painter = androidPainterResource(logoRes),
                contentDescription = source.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                SetupTitle(text = "Move from ${source.label}", colors = colors)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Bring your listening stats, search history, and settings over. Storm shows you everything inside the backup before importing.",
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            color = colors.body,
        )
        Spacer(Modifier.height(16.dp))

        if (preview != null) {
            // Itemized pre-import breakdown card
            val hours = preview.listeningMinutes / 60L
            val mins = preview.listeningMinutes % 60L
            val timeLabel = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            val dateShort = preview.exportedAt.take(10).ifBlank { "Unknown date" }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(0.75.dp, colors.hairline, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = buildString {
                        append("${preview.sourceApp} Backup")
                        if (preview.versionName.isNotBlank()) append(" · v${preview.versionName}")
                        append(" · $dateShort")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.muted,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = preview.months > 0) { onToggleListening(!includeListening) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Listening History & Replay",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.title,
                        )
                        Text(
                            text = if (preview.months > 0) {
                                "${preview.months} months · ${preview.totalPlays} plays · ${preview.uniqueTracks} tracks · ${preview.uniqueArtists} artists ($timeLabel)"
                            } else {
                                "No listening history in this file"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.body,
                        )
                    }
                    com.music.storm.ui.components.IosSwitch(
                        checked = includeListening && preview.months > 0,
                        enabled = preview.months > 0,
                        onCheckedChange = onToggleListening,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = preview.settingsCount > 0) { onToggleSettings(!includeSettings) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings & Preferences (${preview.settingsCount})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.title,
                        )
                        Text(
                            text = if (preview.categories.isNotEmpty()) {
                                preview.categories.joinToString(" · ")
                            } else {
                                "No settings in this file"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.body,
                        )
                    }
                    com.music.storm.ui.components.IosSwitch(
                        checked = includeSettings && preview.settingsCount > 0,
                        enabled = preview.settingsCount > 0,
                        onCheckedChange = onToggleSettings,
                    )
                }
                if (preview.skippedSettingsCount > 0) {
                    Text(
                        text = "${preview.skippedSettingsCount} incompatible ${preview.sourceApp}-only settings will be skipped automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                    )
                }
            }
        } else {
            // Clean Apple-style inset step card + Open App shortcut
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(0.75.dp, colors.hairline, RoundedCornerShape(16.dp)),
            ) {
                MigrationStepRow(
                    number = "1",
                    title = "Export from ${source.label}",
                    body = "Open ${source.label} and go to Settings → Backup & Restore → Export data.",
                    colors = colors,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )
                MigrationStepRow(
                    number = "2",
                    title = "Save the backup file",
                    body = "Save the ${source.fileHint} file anywhere on your device.",
                    colors = colors,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )
                MigrationStepRow(
                    number = "3",
                    title = "Review & import into Storm",
                    body = "Select that file below to see everything inside before importing.",
                    colors = colors,
                )
            }
            Spacer(Modifier.height(12.dp))
            SetupButton(
                label = "Open ${source.label} App",
                onClick = onOpenSourceApp,
                primary = false,
                colors = colors,
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "You can also migrate anytime later in Settings → Backup & Restore.",
            style = MaterialTheme.typography.bodySmall,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colors.muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        if (successMessage != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = successMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.positive,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.negative,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
    }

    if (successMessage != null) {
        SetupButton(
            label = "Get Started",
            onClick = onFinish,
            primary = true,
            colors = colors,
        )
    } else if (preview != null) {
        val canConfirm = !migrating && (
            (includeListening && preview.months > 0) ||
                (includeSettings && preview.settingsCount > 0)
            )
        SetupButton(
            label = if (migrating) "Importing…" else "Confirm & Import",
            onClick = onConfirmImport,
            primary = true,
            enabled = canConfirm,
            colors = colors,
        )
        Spacer(Modifier.height(10.dp))
        SetupButton(
            label = "Choose Different File",
            onClick = onCancelPreview,
            primary = false,
            enabled = !migrating,
            colors = colors,
        )
    } else {
        SetupButton(
            label = if (migrating) "Reading Backup…" else "Select ${source.label} Backup",
            onClick = onPickBackup,
            primary = true,
            enabled = !migrating,
            colors = colors,
        )
        Spacer(Modifier.height(10.dp))
        SetupButton(
            label = "Skip for Now",
            onClick = onFinish,
            primary = false,
            enabled = !migrating,
            colors = colors,
        )
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun MigrationStepRow(
    number: String,
    title: String,
    body: String,
    colors: SetupPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(colors.primaryBg.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.body,
            )
        }
    }
}

@Composable
private fun SetupTitle(text: String, colors: SetupPalette) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        ),
        color = colors.title,
    )
}

@Composable
private fun SetupTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    colors: SetupPalette,
) {
    val style = MaterialTheme.typography.titleLarge.copy(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium,
        color = colors.title,
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = stringResource(R.string.onboarding_name_hint),
                style = style,
                color = colors.muted,
                maxLines = 1,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.title),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SetupButton(
    label: String,
    onClick: () -> Unit,
    primary: Boolean,
    colors: SetupPalette,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "setupBtnScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.38f,
        animationSpec = tween(160),
        label = "setupBtnAlpha",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) colors.primaryBg else colors.secondaryBg)
            .then(
                if (!primary) {
                    Modifier.border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) colors.primaryFg else colors.secondaryFg,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun SetupBackButton(colors: SetupPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.card)
            .border(0.75.dp, colors.hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = StormIcons.ChevronRight,
            contentDescription = stringResource(R.string.onboarding_back),
            tint = colors.title,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { scaleX = -1f },
        )
    }
}

@Composable
private fun StepDots(count: Int, active: Int, colors: SetupPalette) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until count) {
            val selected = i == active
            Box(
                modifier = Modifier
                    .height(5.dp)
                    .width(if (selected) 18.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.title else colors.muted.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
private fun DevicePerformanceStep(
    colors: SetupPalette,
    selectedTier: Int,
    onSelect: (Int) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Choose Your Device Profile",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Pick how Storm renders glass and blur effects for your phone. You can change this anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(28.dp))

        DeviceTierCard(
            title = "High-End Phone",
            subtitle = "Full Glasmio Liquid Glass optics, refractive edges, and progressive top blur.",
            badge = "Glasmio Liquid Glass",
            selected = selectedTier == 0,
            colors = colors,
            onClick = { onSelect(0) },
        )
        Spacer(Modifier.height(14.dp))
        DeviceTierCard(
            title = "Low-End Phone",
            subtitle = "BitChord's 1:1 lightweight frosted blur with lower GPU & battery load for smooth 60fps.",
            badge = "BitChord Blur",
            selected = selectedTier == 1,
            colors = colors,
            onClick = { onSelect(1) },
        )
        Spacer(Modifier.height(14.dp))
        DeviceTierCard(
            title = "Low End Mode",
            subtitle = "Disables Liquid Glass and live blurs completely. Uses solid grey surfaces and simple animations.",
            badge = "No Glass / Fastest",
            selected = selectedTier == 2,
            colors = colors,
            onClick = { onSelect(2) },
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))
        SetupButton(
            label = "Continue",
            colors = colors,
            primary = true,
            onClick = {
                onSelect(selectedTier)
                onContinue()
            },
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun DeviceTierCard(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    colors: SetupPalette,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "deviceTierScale",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(
                width = if (selected) 2.dp else 0.75.dp,
                color = if (selected) colors.title else colors.hairline,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.primaryBg else colors.secondaryBg)
                    .border(0.75.dp, colors.hairline, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.primaryFg else colors.muted,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.body,
        )
    }
}

private const val PAGE_NAME = 0
private const val PAGE_DEVICE_TIER = 1
private const val PAGE_YOUTUBE = 2
private const val PAGE_DISCORD = 3
private const val PAGE_BITCHORD = 4

private const val NAME_LIMIT = 40
