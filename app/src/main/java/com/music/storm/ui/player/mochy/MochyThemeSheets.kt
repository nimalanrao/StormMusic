package com.music.storm.ui.player.mochy

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.music.storm.data.mochy.MochySettingType
import com.music.storm.data.mochy.MochyStyleEntry
import com.music.storm.data.mochy.MochyThemeRegistry
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Glasmio sheet triggered from the "+" button in Player Styles selector to import
 * Mochy player theme styles from a local `.zip` / `.json` file or GitHub / direct URL.
 */
@Composable
fun AddMochyThemeSheet(
    onImported: (MochyStyleEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    var linkInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        errorMsg = null
        scope.launch {
            val res = MochyThemeRegistry.importFromUri(context, uri)
            busy = false
            res.onSuccess { entry ->
                onImported(entry)
                onDismiss()
            }.onFailure { err ->
                errorMsg = err.message ?: "Failed to import theme"
            }
        }
    }

    GlasmioBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        fitContent = true,
        alwaysGlass = true,
        title = "Add Player Theme",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Add Mochy Theme",
                style = MaterialTheme.typography.titleLarge,
                color = onSurface,
            )

            // Pick local .zip / .mochyymodule.zip / manifest.json
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(onSurface.copy(alpha = 0.08f))
                    .border(0.75.dp, onSurface.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !busy) {
                        filePicker.launch(arrayOf("*/*"))
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Choose File",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = onSurface,
                    )
                    Text(
                        text = ".zip or manifest.json",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }

            // Paste GitHub release or direct manifest/zip link
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(onSurface.copy(alpha = 0.08f))
                        .border(0.75.dp, onSurface.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(Modifier.weight(1f)) {
                        if (linkInput.isEmpty()) {
                            Text(
                                text = "GitHub repo or manifest URL",
                                style = MaterialTheme.typography.bodyLarge,
                                color = muted.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = linkInput,
                            onValueChange = { linkInput = it; errorMsg = null },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(Capsule())
                        .background(if (linkInput.isNotBlank() && !busy) accent else onSurface.copy(alpha = 0.14f))
                        .clickable(enabled = linkInput.isNotBlank() && !busy) {
                            busy = true
                            errorMsg = null
                            scope.launch {
                                val res = MochyThemeRegistry.importFromUrl(linkInput)
                                busy = false
                                res.onSuccess { entry ->
                                    onImported(entry)
                                    onDismiss()
                                }.onFailure { err ->
                                    errorMsg = err.message ?: "Failed to load link"
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = "Add Theme",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (linkInput.isNotBlank()) Color.White else muted,
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFF453A),
                )
            }
        }
    }
}

/**
 * Glasmio sheet to tweak a Mochy player theme's custom settings or remove it.
 */
@Composable
fun MochyThemeCustomiseSheet(
    entry: MochyStyleEntry,
    onRemoved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val backdrop = LocalGlassBackdrop.current
    val allValues by MochyThemeRegistry.settingValues.collectAsStateWithLifecycle()
    val values = remember(entry, allValues) {
        MochyThemeRegistry.valuesFor(entry.moduleId, entry.manifest, entry.variantValues)
    }

    val visibleSettings = remember(entry) {
        val keys = entry.player.customiseKeys
        if (keys.isEmpty()) entry.manifest.settings
        else entry.manifest.settings.filter { it.key in keys }
    }

    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        fitContent = true,
        alwaysGlass = true,
        title = entry.displayName,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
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
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.player.customiseTitle ?: entry.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.author.isNotBlank()) {
                        Text(
                            text = "by ${entry.author}",
                            style = MaterialTheme.typography.bodySmall,
                            color = muted,
                        )
                    }
                }
            }

            visibleSettings.forEach { def ->
                val cur = values[def.key] ?: def.defaultValue
                when (def.type) {
                    MochySettingType.TOGGLE -> {
                        val checked = cur.equals("true", ignoreCase = true) || cur == "1"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(def.label, style = MaterialTheme.typography.bodyLarge, color = onSurface, modifier = Modifier.weight(1f))
                            GlasmioSwitch(
                                checked = checked,
                                onCheckedChange = {
                                    MochyThemeRegistry.setSettingValue(entry.moduleId, def.key, it.toString())
                                },
                                backdrop = backdrop,
                            )
                        }
                    }
                    MochySettingType.SLIDER -> {
                        val num = (cur.toFloatOrNull() ?: def.min).coerceIn(def.min, def.max)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(def.label, style = MaterialTheme.typography.bodyLarge, color = onSurface)
                                Text(
                                    text = if (def.step >= 1f) num.roundToInt().toString() else "%.2f".format(num),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted,
                                )
                            }
                            GlasmioSlider(
                                value = num,
                                onValueChange = { v ->
                                    MochyThemeRegistry.setSettingValue(entry.moduleId, def.key, v.toString())
                                },
                                valueRange = def.min..def.max,
                                backdrop = backdrop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    MochySettingType.SELECT -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(def.label, style = MaterialTheme.typography.bodyLarge, color = onSurface)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                def.options.forEach { opt ->
                                    val sel = cur == opt.value
                                    Box(
                                        modifier = Modifier
                                            .clip(Capsule())
                                            .background(if (sel) accent else onSurface.copy(alpha = 0.10f))
                                            .clickable {
                                                MochyThemeRegistry.setSettingValue(entry.moduleId, def.key, opt.value)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = opt.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sel) Color.White else onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    MochySettingType.TEXT -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(def.label, style = MaterialTheme.typography.bodyLarge, color = onSurface)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(onSurface.copy(alpha = 0.08f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                BasicTextField(
                                    value = cur,
                                    onValueChange = {
                                        MochyThemeRegistry.setSettingValue(entry.moduleId, def.key, it)
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(color = onSurface, fontSize = 14.sp),
                                    cursorBrush = SolidColor(accent),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(Capsule())
                    .background(Color(0xFFFF453A).copy(alpha = 0.16f))
                    .clickable {
                        MochyThemeRegistry.removeTheme(entry.moduleId)
                        onRemoved()
                        onDismiss()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF453A),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Remove Theme",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFFF453A),
                )
            }
        }
    }
}
