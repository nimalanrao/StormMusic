package com.music.storm.data.mochy

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Stores, imports, unpacks, and publishes Mochy-Music player theme styles ONLY.
 * Supports local `.zip` / `*.mochyymodule.zip`, standalone `manifest.json`, direct URLs,
 * and GitHub release repo URLs (`github.com/owner/repo`).
 */
object MochyThemeRegistry {

    private const val PREFS_NAME = "storm_mochy_player_themes"
    private const val KEY_MANIFESTS = "manifests_v1"
    private const val KEY_ACTIVE_STYLE = "active_style_key"
    private const val KEY_VALUES_PREFIX = "values_"

    private const val MAX_ZIP_FILES = 200
    private const val MAX_FILE_BYTES = 24L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 48L * 1024L * 1024L
    private const val MAX_MANIFEST_BYTES = 256 * 1024

    private val ALLOWED_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif", "ttf", "otf", "agsl", "sksl")
    private val GITHUB_REPO_REGEX = Regex("""github\.com/([^/\s]+)/([^/\s?#]+)(?:/releases/tag/([^/\s?#]+))?""", RegexOption.IGNORE_CASE)

    private lateinit var appContext: Context
    private lateinit var prefs: SharedPreferences

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _styles = MutableStateFlow<List<MochyStyleEntry>>(emptyList())
    val styles: StateFlow<List<MochyStyleEntry>> = _styles

    private val _activeStyleKey = MutableStateFlow<String?>(null)
    val activeStyleKey: StateFlow<String?> = _activeStyleKey

    private val _settingValues = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val settingValues: StateFlow<Map<String, Map<String, String>>> = _settingValues

    private val fontCache = ConcurrentHashMap<String, FontFamily>()
    private val shaderSourceCache = ConcurrentHashMap<String, String>()

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _activeStyleKey.value = prefs.getString(KEY_ACTIVE_STYLE, null)
        reloadAll()
    }

    fun activeStyle(): MochyStyleEntry? {
        val key = _activeStyleKey.value ?: return null
        return _styles.value.firstOrNull { it.key == key }
    }

    fun select(styleKey: String?) {
        _activeStyleKey.value = styleKey
        if (::prefs.isInitialized) {
            prefs.edit().apply {
                if (styleKey == null) remove(KEY_ACTIVE_STYLE) else putString(KEY_ACTIVE_STYLE, styleKey)
            }.apply()
        }
    }

    fun valuesFor(moduleId: String, manifest: MochyManifest, variantOverrides: Map<String, String> = emptyMap()): Map<String, String> {
        val defaults = manifest.settings.associate { it.key to it.defaultValue }
        val saved = _settingValues.value[moduleId].orEmpty()
        return defaults + saved + variantOverrides
    }

    fun setSettingValue(moduleId: String, key: String, value: String) {
        val current = _settingValues.value[moduleId].orEmpty().toMutableMap()
        current[key] = value
        _settingValues.value = _settingValues.value + (moduleId to current)
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("$KEY_VALUES_PREFIX$moduleId", obj.toString()).apply()
    }

    fun resolveAssetModel(manifest: MochyManifest, relativePath: String?): Any? {
        val clean = MochySkinParser.sanitizeAssetPath(relativePath) ?: return null
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        manifest.assetDir?.let { dir ->
            val file = File(dir, clean)
            if (file.exists() && file.isFile) return file
        }
        manifest.baseUrl?.let { base ->
            val trimmedBase = base.trimEnd('/')
            return "$trimmedBase/$clean"
        }
        return null
    }

    fun fontFamilyFor(manifest: MochyManifest): FontFamily? {
        val spec = manifest.font ?: return null
        val dir = manifest.assetDir ?: return null
        val path = spec.regular ?: spec.bold ?: return null
        val cacheKey = "${manifest.id}|$path"
        fontCache[cacheKey]?.let { return it }
        val file = File(dir, path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val tf = Typeface.createFromFile(file)
            FontFamily(tf).also { fontCache[cacheKey] = it }
        }.getOrNull()
    }

    fun shaderSourceFor(manifest: MochyManifest, relativePath: String?): String? {
        val clean = MochySkinParser.sanitizeAssetPath(relativePath) ?: return null
        val dir = manifest.assetDir ?: return null
        val cacheKey = "${manifest.id}|$clean"
        shaderSourceCache[cacheKey]?.let { return it }
        val file = File(dir, clean)
        if (!file.exists() || !file.isFile || file.length() > 64 * 1024L) return null
        return runCatching {
            file.readText(Charsets.UTF_8).also { shaderSourceCache[cacheKey] = it }
        }.getOrNull()
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<MochyStyleEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read file")
            importBytes(bytes, sourceBaseUrl = null)
        }
    }

    suspend fun importFromUrl(rawInput: String): Result<MochyStyleEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawInput.trim()
            require(trimmed.isNotEmpty()) { "Enter a link" }
            val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }

            // 1. GitHub repository or release URL -> resolve release .zip asset
            val ghMatch = GITHUB_REPO_REGEX.find(normalized)
            if (ghMatch != null && !normalized.endsWith(".json", ignoreCase = true) && !normalized.endsWith(".zip", ignoreCase = true)) {
                val owner = ghMatch.groupValues[1]
                val repo = ghMatch.groupValues[2].removeSuffix(".git")
                val tag = ghMatch.groupValues[3].takeIf { it.isNotBlank() }
                val apiUrl = if (tag != null) {
                    "https://api.github.com/repos/$owner/$repo/releases/tags/$tag"
                } else {
                    "https://api.github.com/repos/$owner/$repo/releases/latest"
                }
                val releaseJson = fetchText(apiUrl)
                val releaseObj = JSONObject(releaseJson)
                val assets = releaseObj.optJSONArray("assets") ?: error("No release assets found")
                var bestUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").lowercase()
                    val dl = asset.optString("browser_download_url")
                    if (dl.isBlank()) continue
                    if (name.contains("mochyymodule") && name.endsWith(".zip")) {
                        bestUrl = dl
                        break
                    }
                    if (bestUrl == null && name.endsWith(".zip")) {
                        bestUrl = dl
                    }
                }
                val zipUrl = bestUrl ?: error("No Mochy theme .zip found in latest release")
                val zipBytes = fetchBytes(zipUrl)
                return@runCatching importBytes(zipBytes, sourceBaseUrl = null)
            }

            // 2. Direct .zip URL
            if (normalized.substringBefore('?').endsWith(".zip", ignoreCase = true)) {
                val zipBytes = fetchBytes(normalized)
                return@runCatching importBytes(zipBytes, sourceBaseUrl = null)
            }

            // 3. Direct manifest.json or base directory URL
            val manifestUrl = if (normalized.substringBefore('?').endsWith(".json", ignoreCase = true)) {
                normalized
            } else {
                normalized.trimEnd('/') + "/manifest.json"
            }
            val bytes = fetchBytes(manifestUrl)
            val baseUrl = manifestUrl.substringBeforeLast('/')
            importBytes(bytes, sourceBaseUrl = baseUrl)
        }
    }

    fun removeTheme(moduleId: String) {
        val currentRaw = loadStoredRecords().toMutableList()
        currentRaw.removeAll { it.moduleId == moduleId }
        saveStoredRecords(currentRaw)
        prefs.edit().remove("$KEY_VALUES_PREFIX$moduleId").apply()
        val dir = themeDirFor(moduleId)
        if (dir.exists()) runCatching { dir.deleteRecursively() }
        fontCache.keys.removeAll { it.startsWith("$moduleId|") }
        shaderSourceCache.keys.removeAll { it.startsWith("$moduleId|") }
        if (_activeStyleKey.value?.startsWith("$moduleId/") == true) {
            select(null)
        }
        reloadAll()
    }

    private fun importBytes(bytes: ByteArray, sourceBaseUrl: String?): MochyStyleEntry {
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

        val manifestJson: String
        val unpackedDir: File?

        if (isZip) {
            val extracted = extractZipManifestAndAssets(bytes)
            manifestJson = extracted.first
            unpackedDir = extracted.second
        } else {
            require(bytes.size <= MAX_MANIFEST_BYTES) { "Manifest file too large" }
            manifestJson = bytes.toString(Charsets.UTF_8)
            unpackedDir = null
        }

        val parsed = MochySkinParser.parse(
            rawJson = manifestJson,
            idPrefix = "local.",
            assetDir = unpackedDir?.absolutePath,
            baseUrl = sourceBaseUrl,
        ) ?: run {
            unpackedDir?.deleteRecursively()
            error("No player theme style found in this Mochy package")
        }

        val finalDir: String? = if (unpackedDir != null) {
            val dest = themeDirFor(parsed.id)
            if (dest.exists()) dest.deleteRecursively()
            dest.parentFile?.mkdirs()
            if (!unpackedDir.renameTo(dest)) {
                unpackedDir.copyRecursively(dest, overwrite = true)
                unpackedDir.deleteRecursively()
            }
            dest.absolutePath
        } else {
            null
        }

        val records = loadStoredRecords().toMutableList()
        records.removeAll { it.moduleId == parsed.id }
        records += StoredThemeRecord(
            moduleId = parsed.id,
            rawJson = manifestJson,
            assetDir = finalDir,
            baseUrl = sourceBaseUrl,
        )
        saveStoredRecords(records)
        reloadAll()

        val firstEntry = _styles.value.firstOrNull { it.moduleId == parsed.id }
            ?: error("Could not register player style")
        return firstEntry
    }

    private fun extractZipManifestAndAssets(zipBytes: ByteArray): Pair<String, File> {
        val tempDir = File(appContext.filesDir, "mochy_themes/_tmp_${System.currentTimeMillis()}")
        tempDir.mkdirs()

        // Pass 1: find manifest.json (at root or inside 1 top-level folder)
        var manifestEntryName: String? = null
        var manifestText: String? = null
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entries = 0
            while (entries < MAX_ZIP_FILES) {
                val entry = zis.nextEntry ?: break
                entries++
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (entry.isDirectory || name.startsWith("__MACOSX/") || name.contains("..")) continue
                val parts = name.split('/')
                if (parts.last().equals("manifest.json", ignoreCase = true) && parts.size <= 2) {
                    val content = readBounded(zis, MAX_MANIFEST_BYTES.toLong())
                    manifestEntryName = name
                    manifestText = content.toString(Charsets.UTF_8)
                    break
                }
            }
        }

        val foundName = manifestEntryName ?: run {
            tempDir.deleteRecursively()
            error("No manifest.json found in zip")
        }
        val foundJson = manifestText ?: run {
            tempDir.deleteRecursively()
            error("Empty manifest.json")
        }
        val rootPrefix = if (foundName.contains('/')) foundName.substringBeforeLast('/') + "/" else ""

        // Pass 2: unpack safe asset files only (images, fonts, shaders — ignore executable/non-theme files)
        val canonicalRoot = tempDir.canonicalFile
        var totalWritten = 0L
        var fileCount = 0
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (fileCount < MAX_ZIP_FILES) {
                val entry = zis.nextEntry ?: break
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (entry.isDirectory || name.startsWith("__MACOSX/") || name.contains("..")) continue
                if (rootPrefix.isNotEmpty() && !name.startsWith(rootPrefix)) continue
                val rel = name.removePrefix(rootPrefix)
                if (rel.isEmpty() || rel.startsWith(".") || rel.equals("manifest.json", ignoreCase = true)) continue
                val ext = rel.substringAfterLast('.', "").lowercase()
                if (ext !in ALLOWED_EXTENSIONS) continue

                val outFile = File(canonicalRoot, rel).canonicalFile
                if (!outFile.path.startsWith(canonicalRoot.path + File.separator)) continue
                outFile.parentFile?.mkdirs()

                val data = readBounded(zis, MAX_FILE_BYTES)
                totalWritten += data.size
                if (totalWritten > MAX_TOTAL_BYTES) {
                    tempDir.deleteRecursively()
                    error("Theme package exceeds size limit")
                }
                outFile.writeBytes(data)
                fileCount++
            }
        }
        return foundJson to tempDir
    }

    private fun readBounded(zis: ZipInputStream, limit: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            total += n
            if (total > limit) error("Zip entry too large")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun fetchText(url: String): String = fetchBytes(url).toString(Charsets.UTF_8)

    private fun fetchBytes(url: String): ByteArray {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Storm-Android/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.bytes() ?: error("Empty response")
        }
    }

    private fun themeDirFor(moduleId: String): File {
        val safe = moduleId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(appContext.filesDir, "mochy_themes/$safe")
    }

    private fun reloadAll() {
        val records = loadStoredRecords()
        val entries = mutableListOf<MochyStyleEntry>()
        val valsMap = mutableMapOf<String, Map<String, String>>()

        for (rec in records) {
            val manifest = MochySkinParser.parse(
                rawJson = rec.rawJson,
                idPrefix = "local.",
                assetDir = rec.assetDir,
                baseUrl = rec.baseUrl,
            ) ?: continue

            val savedJson = prefs.getString("$KEY_VALUES_PREFIX${manifest.id}", null)
            if (savedJson != null) {
                runCatching {
                    val obj = JSONObject(savedJson)
                    val m = mutableMapOf<String, String>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        m[k] = obj.optString(k)
                    }
                    valsMap[manifest.id] = m
                }
            }

            for (player in manifest.players) {
                entries += MochyStyleEntry(
                    key = "${manifest.id}/${player.id}",
                    moduleId = manifest.id,
                    moduleName = manifest.name,
                    author = manifest.author,
                    playerId = player.id,
                    variantId = null,
                    displayName = player.name,
                    player = player,
                    manifest = manifest,
                )
                for (variant in player.variants) {
                    entries += MochyStyleEntry(
                        key = "${manifest.id}/${player.id}/${variant.id}",
                        moduleId = manifest.id,
                        moduleName = manifest.name,
                        author = manifest.author,
                        playerId = player.id,
                        variantId = variant.id,
                        displayName = "${player.name} · ${variant.name}",
                        player = variant.player,
                        manifest = manifest,
                        variantValues = variant.values,
                    )
                }
            }
        }
        _settingValues.value = valsMap
        _styles.value = entries
    }

    private data class StoredThemeRecord(
        val moduleId: String,
        val rawJson: String,
        val assetDir: String?,
        val baseUrl: String?,
    )

    private fun loadStoredRecords(): List<StoredThemeRecord> {
        val raw = prefs.getString(KEY_MANIFESTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                StoredThemeRecord(
                    moduleId = o.optString("moduleId").takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                    rawJson = o.optString("rawJson").takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                    assetDir = o.optString("assetDir").takeIf { it.isNotBlank() },
                    baseUrl = o.optString("baseUrl").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveStoredRecords(records: List<StoredThemeRecord>) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("moduleId", rec.moduleId)
                    put("rawJson", rec.rawJson)
                    if (rec.assetDir != null) put("assetDir", rec.assetDir)
                    if (rec.baseUrl != null) put("baseUrl", rec.baseUrl)
                },
            )
        }
        prefs.edit().putString(KEY_MANIFESTS, arr.toString()).apply()
    }
}
