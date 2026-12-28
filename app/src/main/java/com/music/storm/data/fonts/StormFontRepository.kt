package com.music.storm.data.fonts

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class FontCategory(val label: String) {
    MONOSPACE("Monospace"),
    PIXEL_RETRO("Pixel & Retro"),
    SANS_CLEAN("Sans & Clean"),
    SERIF_CLASSIC("Serif & Classic"),
}

data class MarketplaceFont(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: FontCategory,
    val source: String,
    val downloadUrl: String,
    val fallbackUrl: String? = null,
)

data class InstalledFont(
    val id: String,
    val name: String,
    val path: String,
    val isCustomImport: Boolean,
    val source: String,
    val installedAt: Long = System.currentTimeMillis(),
)

/**
 * Manages Storm's custom font system:
 * - Curated Storm Font Marketplace (Monocraft + Nerd Fonts)
 * - User-imported .ttf / .otf files
 * - Persistent active font selection observable directly by [com.music.storm.ui.theme.StormTheme]
 */
object StormFontRepository {

    private const val PREFS_NAME = "storm_custom_fonts"
    private const val KEY_INSTALLED_JSON = "installed_fonts_json"
    private const val KEY_ACTIVE_ID = "active_font_id"
    private const val KEY_ACTIVE_NAME = "active_font_name"
    private const val KEY_ACTIVE_PATH = "active_font_path"
    private const val FONTS_DIR = "storm_fonts"
    private const val STORM_GITHUB_FONTS_BASE =
        "https://raw.githubusercontent.com/nimalanrao/StormMusic/main/fonts"
    private const val NERD_FONTS_BASE =
        "https://raw.githubusercontent.com/ryanoasis/nerd-fonts/master/patched-fonts"

    val marketplaceCatalog: List<MarketplaceFont> = listOf(
        // Built-in Sans & Clean
        MarketplaceFont(
            id = "mona_sans_expanded",
            name = "Mona Sans Expanded",
            subtitle = "Wide geometric display sans-serif (Built-in)",
            category = FontCategory.SANS_CLEAN,
            source = "Built-in",
            downloadUrl = "asset://fonts/MonaSans_Expanded-Bold.ttf",
        ),
        // Pixel & Retro
        MarketplaceFont(
            id = "monocraft",
            name = "Monocraft",
            subtitle = "Minecraft-inspired programming typeface",
            category = FontCategory.PIXEL_RETRO,
            source = "Monocraft",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/monocraft/Monocraft.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/IdreesInc/Monocraft/main/dist/Monocraft.ttf",
        ),
        // Monospace
        MarketplaceFont(
            id = "jetbrains_mono_nf",
            name = "JetBrainsMono Nerd Font",
            subtitle = "Crisp developer monospace with ligatures",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/jetbrains_mono_nf/JetBrainsMonoNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/JetBrainsMono/Ligatures/JetBrainsMonoNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "fira_code_nf",
            name = "FiraCode Nerd Font",
            subtitle = "Balanced monospace with programming glyphs",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/fira_code_nf/FiraCodeNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/FiraCode/FiraCodeNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "hack_nf",
            name = "Hack Nerd Font",
            subtitle = "High-legibility typeface built for source code",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/hack_nf/HackNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Hack/HackNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "cascadia_code_nf",
            name = "CascadiaCode Nerd Font",
            subtitle = "Modern geometric monospace from Windows Terminal",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/cascadia_code_nf/CaskaydiaCoveNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/CascadiaCode/CaskaydiaCoveNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "meslo_lgs_nf",
            name = "MesloLGS Nerd Font",
            subtitle = "Customized Menlo with refined vertical rhythm",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/meslo_lgs_nf/MesloLGSNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Meslo/S/MesloLGSNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "iosevka_nf",
            name = "Iosevka Nerd Font",
            subtitle = "Slender, space-efficient technical monospace",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/iosevka_nf/IosevkaNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Iosevka/IosevkaNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "space_mono_nf",
            name = "SpaceMono Nerd Font",
            subtitle = "Editorial geometric monospace by Colophon",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/space_mono_nf/SpaceMonoNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/SpaceMono/SpaceMonoNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "ubuntu_mono_nf",
            name = "UbuntuMono Nerd Font",
            subtitle = "Warm humanist monospace with clean curves",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/ubuntu_mono_nf/UbuntuMonoNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/UbuntuMono/UbuntuMonoNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "roboto_mono_nf",
            name = "RobotoMono Nerd Font",
            subtitle = "Clean neo-grotesque fixed-width family",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/roboto_mono_nf/RobotoMonoNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/RobotoMono/RobotoMonoNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "geist_mono_nf",
            name = "GeistMono Nerd Font",
            subtitle = "Swiss-inspired minimalist monospace",
            category = FontCategory.MONOSPACE,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/geist_mono_nf/GeistMonoNerdFont-Regular.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/geistmono/GeistMono%5Bwght%5D.ttf",
        ),
        // Sans & Clean
        MarketplaceFont(
            id = "ubuntu_sans_nf",
            name = "UbuntuSans Nerd Font",
            subtitle = "Friendly humanist sans-serif",
            category = FontCategory.SANS_CLEAN,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/ubuntu_sans_nf/UbuntuSansNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Ubuntu/UbuntuNerdFont-Regular.ttf",
        ),
        MarketplaceFont(
            id = "arimo_nf",
            name = "Arimo Nerd Font",
            subtitle = "Refreshingly clean, metrically compatible sans",
            category = FontCategory.SANS_CLEAN,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/arimo_nf/ArimoNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Arimo/ArimoNerdFont-Regular.ttf",
        ),
        // Serif & Classic
        MarketplaceFont(
            id = "tinos_nf",
            name = "Tinos Nerd Font",
            subtitle = "Classic editorial serif with crisp proportions",
            category = FontCategory.SERIF_CLASSIC,
            source = "Nerd Fonts",
            downloadUrl = "$STORM_GITHUB_FONTS_BASE/tinos_nf/TinosNerdFont-Regular.ttf",
            fallbackUrl = "$NERD_FONTS_BASE/Tinos/TinosNerdFont-Regular.ttf",
        ),
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val fontFamilyCache = ConcurrentHashMap<String, FontFamily>()

    @Volatile
    private var initialized = false

    @Volatile
    private var appPrefs: SharedPreferences? = null

    private val _installedFonts = MutableStateFlow<List<InstalledFont>>(emptyList())
    val installedFonts: StateFlow<List<InstalledFont>> = _installedFonts.asStateFlow()

    private val _activeFontId = MutableStateFlow<String?>(null)
    val activeFontId: StateFlow<String?> = _activeFontId.asStateFlow()

    private val _activeFontName = MutableStateFlow<String?>(null)
    val activeFontName: StateFlow<String?> = _activeFontName.asStateFlow()

    private val _activeFontPath = MutableStateFlow<String?>(null)
    val activeFontPath: StateFlow<String?> = _activeFontPath.asStateFlow()

    private val _activeFontFamily = MutableStateFlow<FontFamily?>(null)
    val activeFontFamily: StateFlow<FontFamily?> = _activeFontFamily.asStateFlow()

    private val _downloadingIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingIds: StateFlow<Set<String>> = _downloadingIds.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            appPrefs = prefs

            val stored = readInstalledList(prefs).filter { File(it.path).let { f -> f.exists() && f.length() > 0L } }.toMutableList()
            ensureBuiltInFonts(context.applicationContext, stored)
            _installedFonts.value = stored
            writeInstalledList(prefs, stored)

            val savedPath = prefs.getString(KEY_ACTIVE_PATH, null)
            val savedId = prefs.getString(KEY_ACTIVE_ID, null)
            val savedName = prefs.getString(KEY_ACTIVE_NAME, null)
            val loadedFamily = loadFontFamily(savedPath)
            if (savedPath != null && loadedFamily != null) {
                _activeFontId.value = savedId
                _activeFontName.value = savedName
                _activeFontPath.value = savedPath
                _activeFontFamily.value = loadedFamily
            } else {
                _activeFontId.value = null
                _activeFontName.value = null
                _activeFontPath.value = null
                _activeFontFamily.value = null
                if (savedPath != null) {
                    prefs.edit()
                        .remove(KEY_ACTIVE_ID)
                        .remove(KEY_ACTIVE_NAME)
                        .remove(KEY_ACTIVE_PATH)
                        .apply()
                }
            }
            initialized = true
        }
    }

    fun selectFont(id: String, name: String, path: String): Boolean {
        val family = loadFontFamily(path) ?: return false
        _activeFontId.value = id
        _activeFontName.value = name
        _activeFontPath.value = path
        _activeFontFamily.value = family
        appPrefs?.edit()
            ?.putString(KEY_ACTIVE_ID, id)
            ?.putString(KEY_ACTIVE_NAME, name)
            ?.putString(KEY_ACTIVE_PATH, path)
            ?.apply()
        return true
    }

    fun clearCustomFont() {
        _activeFontId.value = null
        _activeFontName.value = null
        _activeFontPath.value = null
        _activeFontFamily.value = null
        appPrefs?.edit()
            ?.remove(KEY_ACTIVE_ID)
            ?.remove(KEY_ACTIVE_NAME)
            ?.remove(KEY_ACTIVE_PATH)
            ?.apply()
    }

    fun loadFontFamily(path: String?): FontFamily? {
        if (path.isNullOrBlank()) return null
        fontFamilyCache[path]?.let { return it }
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        return runCatching {
            val typeface = Typeface.createFromFile(file)
            FontFamily(typeface).also { fontFamilyCache[path] = it }
        }.getOrNull()
    }

    suspend fun downloadMarketplaceFont(
        context: Context,
        font: MarketplaceFont,
    ): Result<InstalledFont> {
        init(context)
        if (font.id in _downloadingIds.value) {
            return Result.failure(IllegalStateException("Already downloading ${font.name}"))
        }
        _downloadingIds.update { it + font.id }
        return try {
            withContext(Dispatchers.IO) {
                val fontsDir = File(context.applicationContext.filesDir, FONTS_DIR).apply { mkdirs() }
                val destFile = File(fontsDir, "${font.id}.ttf")
                val tempFile = File(fontsDir, "${font.id}.ttf.tmp")

                if (font.downloadUrl.startsWith("asset://")) {
                    val assetPath = font.downloadUrl.removePrefix("asset://")
                    context.applicationContext.assets.open(assetPath).use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    validateFontFile(destFile)
                    val installed = InstalledFont(
                        id = font.id,
                        name = font.name,
                        path = destFile.absolutePath,
                        isCustomImport = false,
                        source = font.source,
                    )
                    val updated = (_installedFonts.value.filterNot { it.id == installed.id } + installed)
                    _installedFonts.value = updated
                    appPrefs?.let { writeInstalledList(it, updated) }
                    fontFamilyCache.remove(destFile.absolutePath)
                    return@withContext Result.success(installed)
                }

                val urls = listOfNotNull(font.downloadUrl, font.fallbackUrl)
                var lastError: Throwable? = null
                var downloaded = false

                for (url in urls) {
                    try {
                        downloadFile(url, tempFile)
                        validateFontFile(tempFile)
                        if (destFile.exists()) destFile.delete()
                        if (!tempFile.renameTo(destFile)) {
                            tempFile.copyTo(destFile, overwrite = true)
                            tempFile.delete()
                        }
                        downloaded = true
                        break
                    } catch (t: Throwable) {
                        tempFile.delete()
                        lastError = t
                    }
                }

                if (!downloaded) {
                    return@withContext Result.failure(
                        lastError ?: IOException("Failed to download ${font.name}")
                    )
                }

                fontFamilyCache.remove(destFile.absolutePath)
                val installed = InstalledFont(
                    id = font.id,
                    name = font.name,
                    path = destFile.absolutePath,
                    isCustomImport = false,
                    source = font.source,
                )
                upsertInstalledFont(installed)
                Result.success(installed)
            }
        } finally {
            _downloadingIds.update { it - font.id }
        }
    }

    suspend fun importCustomFont(context: Context, uri: Uri): Result<InstalledFont> {
        init(context)
        return withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val rawFileName = resolveDisplayName(appContext, uri)
                    ?: throw IOException("Only .ttf and .otf font files are supported")
                val lower = rawFileName.lowercase()
                val ext = when {
                    lower.endsWith(".otf") -> "otf"
                    lower.endsWith(".ttf") -> "ttf"
                    else -> throw IOException("Only .ttf and .otf font files can be imported")
                }
                val displayName = rawFileName
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .ifBlank { "Custom Font" }

                val safeName = displayName
                    .replace(Regex("[^A-Za-z0-9]+"), "_")
                    .trim('_')
                    .take(40)
                    .ifBlank { "font" }

                val timestamp = System.currentTimeMillis()
                val fontsDir = File(appContext.filesDir, FONTS_DIR).apply { mkdirs() }
                val destFile = File(fontsDir, "custom_${timestamp}_${safeName}.$ext")

                val input = appContext.contentResolver.openInputStream(uri)
                    ?: throw IOException("Unable to open selected font file")
                input.use { stream ->
                    destFile.outputStream().use { out ->
                        stream.copyTo(out)
                    }
                }

                try {
                    validateFontFile(destFile)
                } catch (t: Throwable) {
                    destFile.delete()
                    throw t
                }

                val installed = InstalledFont(
                    id = "custom_$timestamp",
                    name = displayName,
                    path = destFile.absolutePath,
                    isCustomImport = true,
                    source = "Imported",
                    installedAt = timestamp,
                )
                upsertInstalledFont(installed)
                installed
            }
        }
    }

    fun deleteFont(context: Context, id: String) {
        init(context)
        val current = _installedFonts.value
        val target = current.firstOrNull { it.id == id } ?: return
        fontFamilyCache.remove(target.path)
        runCatching { File(target.path).delete() }

        val updated = current.filterNot { it.id == id }
        _installedFonts.value = updated
        appPrefs?.let { writeInstalledList(it, updated) }

        if (_activeFontId.value == id) {
            clearCustomFont()
        }
    }

    private fun upsertInstalledFont(font: InstalledFont) {
        val updated = _installedFonts.value.filterNot { it.id == font.id } + font
        _installedFonts.value = updated
        appPrefs?.let { writeInstalledList(it, updated) }
    }

    private fun downloadFile(url: String, dest: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "StormMusic-Android")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            val body = response.body ?: throw IOException("Empty response body")
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
    }

    private fun validateFontFile(file: File) {
        if (!file.exists() || file.length() < 1024L) {
            throw IOException("Font file is empty or corrupt")
        }
        val header = ByteArray(4)
        file.inputStream().use { it.read(header) }
        val isTtf = header[0] == 0x00.toByte() && header[1] == 0x01.toByte() &&
            header[2] == 0x00.toByte() && header[3] == 0x00.toByte()
        val isOtf = header[0] == 'O'.code.toByte() && header[1] == 'T'.code.toByte() &&
            header[2] == 'T'.code.toByte() && header[3] == 'O'.code.toByte()
        val isTrue = header[0] == 't'.code.toByte() && header[1] == 'r'.code.toByte() &&
            header[2] == 'u'.code.toByte() && header[3] == 'e'.code.toByte()
        val isTtc = header[0] == 't'.code.toByte() && header[1] == 't'.code.toByte() &&
            header[2] == 'c'.code.toByte() && header[3] == 'f'.code.toByte()
        if (!isTtf && !isOtf && !isTrue && !isTtc) {
            throw IOException("Selected file is not a valid .ttf or .otf font")
        }
        try {
            Typeface.createFromFile(file)
        } catch (t: Throwable) {
            throw IOException("File is not a valid TTF/OTF font", t)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun readInstalledList(prefs: SharedPreferences): List<InstalledFont> {
        val raw = prefs.getString(KEY_INSTALLED_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val path = obj.optString("path")
                    if (id.isNotBlank() && name.isNotBlank() && path.isNotBlank()) {
                        add(
                            InstalledFont(
                                id = id,
                                name = name,
                                path = path,
                                isCustomImport = obj.optBoolean("isCustomImport", false),
                                source = obj.optString("source", "Custom"),
                                installedAt = obj.optLong("installedAt", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeInstalledList(prefs: SharedPreferences, list: List<InstalledFont>) {
        val array = JSONArray()
        list.forEach { font ->
            array.put(
                JSONObject().apply {
                    put("id", font.id)
                    put("name", font.name)
                    put("path", font.path)
                    put("isCustomImport", font.isCustomImport)
                    put("source", font.source)
                    put("installedAt", font.installedAt)
                }
            )
        }
        prefs.edit().putString(KEY_INSTALLED_JSON, array.toString()).apply()
    }

    private fun ensureBuiltInFonts(context: Context, installed: MutableList<InstalledFont>) {
        val fontsDir = File(context.filesDir, FONTS_DIR).apply { mkdirs() }
        marketplaceCatalog
            .filter { it.downloadUrl.startsWith("asset://") }
            .forEach { font ->
                val destFile = File(fontsDir, "${font.id}.ttf")
                runCatching {
                    if (!destFile.exists() || destFile.length() == 0L) {
                        val assetPath = font.downloadUrl.removePrefix("asset://")
                        context.assets.open(assetPath).use { input ->
                            destFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    if (destFile.exists() && destFile.length() > 0L && installed.none { it.id == font.id }) {
                        installed.add(
                            0,
                            InstalledFont(
                                id = font.id,
                                name = font.name,
                                path = destFile.absolutePath,
                                isCustomImport = false,
                                source = font.source,
                            ),
                        )
                    }
                }
            }
    }
}
