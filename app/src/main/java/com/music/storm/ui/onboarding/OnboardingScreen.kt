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
            if (!signedIn) add(PAGE_YOUTUBE)
            add(PAGE_DISCORD)
            add(PAGE_BITCHORD)
        }
    }
    var page by rememberSaveable { mutableIntStateOf(PAGE_NAME) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var migrationSuccess by remember { mutableStateOf<String?>(null) }
    var migrationError by remember { mutableStateOf<String?>(null) }
    var migrating by remember { mutableStateOf(false) }

    val bitChordPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        migrating = true
        migrationError = null
        scope.launch {
            Backup.importBitChordFrom(context, uri, preserveOnboarding = true).fold(
                onSuccess = { summary ->
                    migrating = false
                    val monthsLabel = if (summary.months == 1) "1 month" else "${summary.months} months"
                    migrationSuccess = "Imported $monthsLabel of listening and ${summary.settings} settings from BitChord."
                },
                onFailure = { err ->
                    migrating = false
                    migrationError = err.message ?: "Couldn't read that BitChord backup."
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

                        else -> BitChordMigrationStep(
                            colors = colors,
                            migrating = migrating,
                            successMessage = migrationSuccess,
                            errorMessage = migrationError,
                            onPickBackup = { bitChordPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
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
private fun ColumnScope.BitChordMigrationStep(
    colors: SetupPalette,
    migrating: Boolean,
    successMessage: String?,
    errorMessage: String?,
    onPickBackup: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(20.dp))
        Image(
            painter = androidPainterResource(R.drawable.ic_bitchord_logo),
            contentDescription = "BitChord",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(0.75.dp, colors.hairline, RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.height(18.dp))
        SetupTitle(text = "Move from BitChord", colors = colors)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Bring your listening stats, search history, and settings over. Storm formats your BitChord backup automatically.",
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = colors.body,
        )
        Spacer(Modifier.height(20.dp))

        // Clean Apple-style inset step card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.card)
                .border(0.75.dp, colors.hairline, RoundedCornerShape(16.dp)),
        ) {
            MigrationStepRow(
                number = "1",
                title = "Export from BitChord",
                body = "Open BitChord and go to Settings → Backup & Restore → Export data.",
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
                body = "Save the bitchord-backup.json file anywhere on your device.",
                colors = colors,
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 52.dp),
                thickness = 0.5.dp,
                color = colors.hairline,
            )
            MigrationStepRow(
                number = "3",
                title = "Import into Storm",
                body = "Select that file below and Storm will format everything automatically.",
                colors = colors,
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "You can also do this anytime later in Settings → Backup & Restore.",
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
    } else {
        SetupButton(
            label = if (migrating) "Importing…" else "Import BitChord Backup",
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

private const val PAGE_NAME = 0
private const val PAGE_YOUTUBE = 1
private const val PAGE_DISCORD = 2
private const val PAGE_BITCHORD = 3

private const val NAME_LIMIT = 40
