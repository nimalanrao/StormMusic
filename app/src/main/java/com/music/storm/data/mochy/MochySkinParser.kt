package com.music.storm.data.mochy

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.json.JSONArray
import org.json.JSONObject

/**
 * Forgiving 1:1 parser for Mochy-Music player theme `manifest.json` files.
 * Parses ONLY player theme definitions (`player`, `players`, `variants`, `styles`, `font`,
 * `settings`, `customise`), safely ignoring all non-player Mochy module fields.
 */
object MochySkinParser {

    private const val MAX_PLAYERS = 6
    private const val MAX_VARIANTS = 8
    private const val MAX_BLOCKS = 48
    private const val MAX_DEPTH = 5
    private const val MAX_BG_LAYERS = 4
    private val SAFE_ID = Regex("[^a-z0-9_-]")
    private val SAFE_PATH = Regex("^[A-Za-z0-9_./\\-\\s]+$")
    private val SAFE_SVG = Regex("^[0-9eE.+\\-,\\sMmLlHhVvCcSsQqTtAaZz]+$")

    fun parse(
        rawJson: String,
        idPrefix: String = "local.",
        assetDir: String? = null,
        baseUrl: String? = null,
    ): MochyManifest? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val rawName = root.str("name")?.take(48)?.takeIf { it.isNotBlank() } ?: return null
        val rawId = root.str("id")?.lowercase()?.replace(SAFE_ID, "")?.take(40)
            ?.takeIf { it.isNotBlank() }
            ?: rawName.lowercase().replace(SAFE_ID, "").take(32).ifBlank { "theme" }
        val moduleId = if (rawId.startsWith(idPrefix)) rawId else "$idPrefix$rawId"

        val fontObj = root.optJSONObject("font")
        val font = fontObj?.let {
            val reg = sanitizeAssetPath(it.str("regular"))
            val bold = sanitizeAssetPath(it.str("bold"))
            if (reg != null || bold != null) MochyFontSpec(regular = reg, bold = bold) else null
        }

        val settings = parseSettings(root.optJSONArray("settings"))

        val players = mutableListOf<MochySkinPlayer>()
        root.optJSONObject("player")?.let { pObj ->
            parsePlayer(pObj, defaultId = "main", defaultName = rawName)?.let { players += it }
        }
        root.optJSONArray("players")?.let { arr ->
            for (i in 0 until minOf(arr.length(), MAX_PLAYERS)) {
                val pObj = arr.optJSONObject(i) ?: continue
                if (players.size >= MAX_PLAYERS) break
                parsePlayer(pObj, defaultId = "player${i + 1}", defaultName = "$rawName ${i + 1}")
                    ?.let { players += it }
            }
        }
        if (players.isEmpty()) return null

        return MochyManifest(
            id = moduleId,
            name = rawName,
            version = root.str("version")?.take(24) ?: "1.0",
            description = root.str("description")?.take(240) ?: "",
            author = root.str("author")?.take(48) ?: "",
            icon = sanitizeAssetPath(root.str("icon")),
            banner = sanitizeAssetPath(root.str("banner")),
            font = font,
            settings = settings,
            players = players,
            assetDir = assetDir,
            baseUrl = baseUrl,
        )
    }

    private fun parseSettings(arr: JSONArray?): List<MochySettingDef> {
        if (arr == null) return emptyList()
        val out = mutableListOf<MochySettingDef>()
        for (i in 0 until minOf(arr.length(), 24)) {
            val obj = arr.optJSONObject(i) ?: continue
            val key = obj.str("key")?.take(40)?.takeIf { it.isNotBlank() } ?: continue
            val label = obj.str("label")?.take(48)?.ifBlank { key } ?: key
            val typeStr = obj.str("type")?.lowercase() ?: "text"
            val type = when (typeStr) {
                "toggle", "bool", "boolean", "switch" -> MochySettingType.TOGGLE
                "slider", "range", "number" -> MochySettingType.SLIDER
                "select", "choice", "options" -> MochySettingType.SELECT
                else -> MochySettingType.TEXT
            }
            val options = mutableListOf<MochySettingOption>()
            obj.optJSONArray("options")?.let { optArr ->
                for (j in 0 until minOf(optArr.length(), 20)) {
                    val o = optArr.opt(j)
                    when (o) {
                        is JSONObject -> {
                            val v = o.str("value") ?: continue
                            options += MochySettingOption(v, o.str("label") ?: v)
                        }
                        is String -> options += MochySettingOption(o, o)
                    }
                }
            }
            val min = obj.flt("min") ?: 0f
            val max = (obj.flt("max") ?: 1f).coerceAtLeast(min + 0.01f)
            val step = (obj.flt("step") ?: 0.1f).coerceAtLeast(0.01f)
            out += MochySettingDef(
                key = key,
                label = label,
                type = type,
                defaultValue = obj.str("default") ?: when (type) {
                    MochySettingType.TOGGLE -> "false"
                    MochySettingType.SLIDER -> min.toString()
                    MochySettingType.SELECT -> options.firstOrNull()?.value.orEmpty()
                    MochySettingType.TEXT -> ""
                },
                hint = obj.str("hint") ?: "",
                min = min,
                max = max,
                step = step,
                options = options,
            )
        }
        return out
    }

    private fun parsePlayer(
        obj: JSONObject,
        defaultId: String,
        defaultName: String,
        parseVariants: Boolean = true,
    ): MochySkinPlayer? {
        val stylesMap = parseStyleRules(obj.optJSONObject("styles"))
        val blocks = parseBlockList(obj.optJSONArray("blocks"), stylesMap, depth = 0)
        if (blocks.isEmpty()) return null

        val header = parseBlockList(obj.optJSONArray("header"), stylesMap, depth = 0).take(8)
        val id = obj.str("id")?.lowercase()?.replace(SAFE_ID, "")?.take(40)
            ?.takeIf { it.isNotBlank() } ?: defaultId
        val name = obj.str("name")?.take(40)?.takeIf { it.isNotBlank() } ?: defaultName

        val backgrounds = parseBackgrounds(obj.opt("background"))
        val dim = (obj.flt("dim") ?: 0f).coerceIn(0f, 0.9f)
        val paddingDp = (obj.flt("padding") ?: 24f).coerceIn(0f, 64f)
        val align = parseAlign(obj.str("align"))
        val scroll = obj.bool("scroll") ?: false
        val handle = obj.bool("handle") ?: true
        val designWidth = (obj.flt("designWidth") ?: obj.flt("fit"))?.coerceIn(200f, 1600f)

        var scale = 1f
        var scaleSetting: String? = null
        when (val sVal = obj.opt("scale")) {
            is Number -> scale = sVal.toFloat().coerceIn(0.5f, 2.0f)
            is String -> {
                if (sVal.startsWith("$")) {
                    scaleSetting = sVal.removePrefix("$").trim().takeIf { it.isNotBlank() }
                } else {
                    sVal.toFloatOrNull()?.let { scale = it.coerceIn(0.5f, 2.0f) }
                }
            }
            is JSONObject -> {
                scale = (sVal.flt("value") ?: 1f).coerceIn(0.5f, 2.0f)
                scaleSetting = sVal.str("setting")?.takeIf { it.isNotBlank() }
            }
        }

        val (customiseTitle, customiseKeys) = parseCustomise(obj.opt("customise"))
        val menuSide = parseMenuSide(obj.opt("menuButton"))

        val flags = BlockFeatureFlags()
        scanFeatures(blocks, flags)
        scanFeatures(header, flags)
        if (backgrounds.any { it.type == "shader" }) flags.usesMotion = true

        val variants = if (parseVariants) {
            val varArr = obj.optJSONArray("variants") ?: obj.optJSONArray("substyles")
            parseVariants(obj, varArr, id, name)
        } else {
            emptyList()
        }

        return MochySkinPlayer(
            id = id,
            name = name,
            backgrounds = backgrounds,
            dim = dim,
            paddingDp = paddingDp,
            align = align,
            scroll = scroll,
            handle = handle,
            designWidth = designWidth,
            scale = scale,
            scaleSetting = scaleSetting,
            header = header,
            blocks = blocks,
            variants = variants,
            customiseTitle = customiseTitle,
            customiseKeys = customiseKeys,
            menuButtonSide = menuSide,
            usesAudio = flags.usesAudio,
            usesLyrics = flags.usesLyrics,
            usesQueue = flags.usesQueue,
            usesMotion = flags.usesMotion,
        )
    }

    private fun parseVariants(
        baseObj: JSONObject,
        arr: JSONArray?,
        baseId: String,
        baseName: String,
    ): List<MochySkinVariant> {
        if (arr == null) return emptyList()
        val out = mutableListOf<MochySkinVariant>()
        for (i in 0 until minOf(arr.length(), MAX_VARIANTS)) {
            val vObj = arr.optJSONObject(i) ?: continue
            val vid = vObj.str("id")?.lowercase()?.replace(SAFE_ID, "")?.take(32)
                ?.takeIf { it.isNotBlank() } ?: "v${i + 1}"
            val vName = vObj.str("name")?.take(40)?.takeIf { it.isNotBlank() } ?: "$baseName ${i + 1}"
            val merged = mergeJson(baseObj, vObj)
            merged.remove("variants")
            merged.remove("substyles")
            val parsed = parsePlayer(merged, defaultId = baseId, defaultName = vName, parseVariants = false)
                ?: continue
            val vals = mutableMapOf<String, String>()
            vObj.optJSONObject("values")?.let { valObj ->
                val keys = valObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    valObj.str(k)?.let { vals[k] = it }
                }
            }
            out += MochySkinVariant(id = vid, name = vName, values = vals, player = parsed)
        }
        return out
    }

    private fun mergeJson(base: JSONObject, overlay: JSONObject): JSONObject {
        val result = JSONObject(base.toString())
        val keys = overlay.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k == "values") continue
            val ov = overlay.opt(k)
            if ((k == "styles" || k == "keyframes") && ov is JSONObject && result.opt(k) is JSONObject) {
                val mergedMap = JSONObject(result.getJSONObject(k).toString())
                val subKeys = ov.keys()
                while (subKeys.hasNext()) {
                    val sk = subKeys.next()
                    mergedMap.put(sk, ov.opt(sk))
                }
                result.put(k, mergedMap)
            } else {
                result.put(k, ov)
            }
        }
        return result
    }

    private fun parseStyleRules(obj: JSONObject?): Map<String, JSONObject> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, JSONObject>()
        val keys = obj.keys()
        var count = 0
        while (keys.hasNext() && count < 48) {
            val k = keys.next()
            val v = obj.optJSONObject(k) ?: continue
            out[k.trim()] = v
            count++
        }
        return out
    }

    private fun cascadeBlock(raw: JSONObject, styles: Map<String, JSONObject>): JSONObject {
        if (styles.isEmpty()) return raw
        val type = raw.str("type")?.lowercase()
        val classes = raw.str("class")?.split(Regex("\\s+"))?.filter { it.isNotBlank() }.orEmpty()
        val hasTypeRule = type != null && styles.containsKey(type)
        val hasClassRule = classes.any { styles.containsKey(".$it") || styles.containsKey(it) }
        if (!hasTypeRule && !hasClassRule) return raw

        val merged = JSONObject()
        if (hasTypeRule && type != null) copyInto(styles[type]!!, merged)
        for (cls in classes) {
            styles[".$cls"]?.let { copyInto(it, merged) }
            styles[cls]?.let { copyInto(it, merged) }
        }
        copyInto(raw, merged)
        return merged
    }

    private fun copyInto(src: JSONObject, dst: JSONObject) {
        val keys = src.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            dst.put(k, src.opt(k))
        }
    }

    private fun parseBackgrounds(raw: Any?): List<MochySkinBackground> {
        return when (raw) {
            is JSONObject -> listOf(parseSingleBackground(raw))
            is JSONArray -> {
                val list = mutableListOf<MochySkinBackground>()
                for (i in 0 until minOf(raw.length(), MAX_BG_LAYERS)) {
                    val item = raw.opt(i)
                    when (item) {
                        is JSONObject -> list += parseSingleBackground(item)
                        is String -> list += MochySkinBackground(type = item)
                    }
                }
                list.ifEmpty { listOf(MochySkinBackground(type = "ambient")) }
            }
            is String -> listOf(MochySkinBackground(type = raw))
            else -> listOf(MochySkinBackground(type = "ambient"))
        }
    }

    private fun parseSingleBackground(obj: JSONObject): MochySkinBackground {
        val type = obj.str("type") ?: "ambient"
        val colors = parseColorArray(obj.optJSONArray("colors"))
        val uniforms = parseUniforms(obj.optJSONObject("uniforms"))
        val fallback = obj.opt("fallback")?.let { fb ->
            when (fb) {
                is JSONObject -> parseSingleBackground(fb)
                is String -> MochySkinBackground(type = fb)
                else -> null
            }
        }
        return MochySkinBackground(
            type = type,
            color = parseSkinColor(obj.opt("color")),
            colors = colors,
            image = sanitizeAssetPath(obj.str("image")),
            shader = sanitizeAssetPath(obj.str("shader")),
            uniforms = uniforms,
            blurDp = (obj.flt("blur") ?: 36f).coerceIn(0f, 80f),
            dim = (obj.flt("dim") ?: 0f).coerceIn(0f, 0.9f),
            opacity = (obj.flt("opacity") ?: 1f).coerceIn(0f, 1f),
            fallback = fallback,
        )
    }

    private fun parseBlockList(
        arr: JSONArray?,
        styles: Map<String, JSONObject>,
        depth: Int,
    ): List<MochySkinBlock> {
        if (arr == null || depth > MAX_DEPTH) return emptyList()
        val out = mutableListOf<MochySkinBlock>()
        for (i in 0 until minOf(arr.length(), MAX_BLOCKS)) {
            val raw = arr.optJSONObject(i) ?: continue
            parseBlock(cascadeBlock(raw, styles), styles, depth)?.let { out += it }
        }
        return out
    }

    private fun parseBlock(
        obj: JSONObject,
        styles: Map<String, JSONObject>,
        depth: Int,
    ): MochySkinBlock? {
        val type = obj.str("type")?.lowercase() ?: return null
        val style = parseBlockStyle(obj)
        return when (type) {
            "cover", "artwork" -> {
                val aspect = parseAspect(obj.opt("aspect"))
                MochySkinBlock.Cover(
                    shape = obj.str("shape")?.lowercase() ?: "rounded",
                    cornerDp = (obj.flt("corner") ?: 20f).coerceIn(0f, 80f),
                    sizeFraction = (obj.flt("size") ?: 0.84f).coerceIn(0.1f, 1f),
                    widthDp = obj.flt("width")?.coerceIn(32f, 600f),
                    heightDp = obj.flt("height")?.coerceIn(32f, 600f),
                    aspect = aspect,
                    fitContain = obj.str("fit")?.equals("fit", ignoreCase = true) == true,
                    spin = obj.bool("spin") ?: false,
                    spinSpeed = (obj.flt("spinSpeed") ?: 1f).coerceIn(0.1f, 4f),
                    frame = sanitizeAssetPath(obj.str("frame")),
                    shadow = obj.bool("shadow") ?: true,
                    bleed = obj.bool("bleed") ?: obj.bool("fadeBottom") ?: false,
                    style = style,
                )
            }
            "title", "artist", "album" -> MochySkinBlock.SongField(
                field = type,
                text = parseText(obj),
                style = style,
            )
            "text", "label" -> {
                val content = obj.str("text")?.take(240) ?: return null
                MochySkinBlock.Label(template = content, text = parseText(obj), style = style)
            }
            "time" -> MochySkinBlock.Time(
                show = obj.str("show")?.lowercase() ?: "elapsed",
                text = parseText(obj),
                style = style,
            )
            "image", "picture" -> {
                val img = obj.str("image") ?: return null
                MochySkinBlock.Picture(
                    image = img,
                    fallback = sanitizeAssetPath(obj.str("fallback")),
                    widthDp = obj.flt("width")?.coerceIn(8f, 600f),
                    heightDp = obj.flt("height")?.coerceIn(8f, 600f),
                    cornerDp = (obj.flt("corner") ?: 0f).coerceIn(0f, 80f),
                    fitContain = obj.str("fit")?.equals("fit", ignoreCase = true) == true,
                    tint = parseSkinColor(obj.opt("tint")),
                    style = style,
                )
            }
            "progress", "scrubber", "seek" -> MochySkinBlock.Progress(
                barStyle = obj.str("style")?.lowercase() ?: "line",
                color = parseSkinColor(obj.opt("color")),
                track = parseSkinColor(obj.opt("track")),
                times = obj.bool("times") ?: true,
                seek = obj.bool("seek") ?: true,
                style = style,
            )
            "volume" -> MochySkinBlock.Volume(
                barStyle = obj.str("style")?.lowercase() ?: "line",
                color = parseSkinColor(obj.opt("color")),
                track = parseSkinColor(obj.opt("track")),
                icons = obj.bool("icons") ?: true,
                style = style,
            )
            "controls", "transport" -> MochySkinBlock.Controls(
                sizeDp = (obj.flt("size") ?: 56f).coerceIn(28f, 96f),
                plain = obj.str("style")?.equals("plain", ignoreCase = true) == true,
                fill = parseSkinColor(obj.opt("color")),
                icon = parseSkinColor(obj.opt("icon")),
                style = style,
            )
            "button" -> {
                val action = obj.str("action") ?: obj.str("toggle")?.let { "toggle" } ?: "playPause"
                val setObj = obj.optJSONObject("set")
                MochySkinBlock.Button(
                    action = action,
                    toggleKey = obj.str("toggle"),
                    setKey = setObj?.str("key"),
                    setValue = setObj?.str("value"),
                    sizeDp = (obj.flt("size") ?: 44f).coerceIn(24f, 96f),
                    color = parseSkinColor(obj.opt("color")),
                    fill = parseSkinColor(obj.opt("fill")),
                    image = sanitizeAssetPath(obj.str("image")),
                    imageOn = sanitizeAssetPath(obj.str("imageOn")),
                    style = style,
                )
            }
            "lyrics" -> MochySkinBlock.Lyrics(
                mode = obj.str("style")?.lowercase() ?: "default",
                heightDp = (obj.flt("height") ?: 160f).coerceIn(48f, 520f),
                sizeSp = (obj.flt("size") ?: 20f).coerceIn(11f, 44f),
                color = parseSkinColor(obj.opt("color")),
                activeColor = parseSkinColor(obj.opt("active")),
                align = parseTextAlign(obj.str("align")),
                blurDp = (obj.flt("blur") ?: 0f).coerceIn(0f, 12f),
                edgeFade = obj.bool("edgeFade") ?: true,
                seek = obj.bool("seek") ?: true,
                gapDp = (obj.flt("gap") ?: 10f).coerceIn(2f, 32f),
                style = style,
            )
            "visualizer", "spectrum" -> MochySkinBlock.Visualizer(
                vizStyle = obj.str("style")?.lowercase() ?: "bars",
                count = (obj.flt("count")?.toInt() ?: 24).coerceIn(4, 40),
                heightDp = (obj.flt("height") ?: 56f).coerceIn(16f, 400f),
                color = parseSkinColor(obj.opt("color")),
                fill = (obj.flt("fill") ?: 0.65f).coerceIn(0.1f, 1f),
                round = obj.bool("round") ?: true,
                style = style,
            )
            "space", "spacer" -> MochySkinBlock.Space(
                sizeDp = (obj.flt("size") ?: 12f).coerceIn(0f, 300f),
                style = style.copy(grow = obj.bool("grow") ?: style.grow),
            )
            "row" -> MochySkinBlock.RowBlock(
                blocks = parseBlockList(obj.optJSONArray("blocks"), styles, depth + 1),
                gapDp = (obj.flt("gap") ?: 10f).coerceIn(0f, 80f),
                align = parseAlign(obj.str("align")),
                style = style,
            )
            "column" -> MochySkinBlock.ColumnBlock(
                blocks = parseBlockList(obj.optJSONArray("blocks"), styles, depth + 1),
                gapDp = (obj.flt("gap") ?: 10f).coerceIn(0f, 80f),
                align = parseAlign(obj.str("align")),
                style = style,
            )
            "stack" -> MochySkinBlock.StackBlock(
                blocks = parseBlockList(obj.optJSONArray("blocks"), styles, depth + 1),
                align = obj.str("align")?.lowercase() ?: "center",
                heightDp = obj.flt("height")?.coerceIn(20f, 700f),
                style = style,
            )
            "box", "panel", "card" -> {
                val glassRaw = obj.opt("glass")
                val glassEnabled = when (glassRaw) {
                    is Boolean -> glassRaw
                    is Number -> glassRaw.toFloat() > 0f
                    is JSONObject -> true
                    else -> false
                }
                val glassBlur = when (glassRaw) {
                    is Number -> glassRaw.toFloat().coerceIn(4f, 60f)
                    is JSONObject -> (glassRaw.flt("blur") ?: 20f).coerceIn(4f, 60f)
                    else -> 20f
                }
                MochySkinBlock.PanelBox(
                    blocks = parseBlockList(obj.optJSONArray("blocks"), styles, depth + 1),
                    horizontal = obj.str("direction")?.equals("row", ignoreCase = true) == true,
                    gapDp = (obj.flt("gap") ?: 8f).coerceIn(0f, 80f),
                    paddingDp = (obj.flt("padding") ?: 14f).coerceIn(0f, 80f),
                    cornerDp = (obj.flt("corner") ?: 20f).coerceIn(0f, 300f),
                    fill = parseSkinColor(obj.opt("fill") ?: obj.opt("color")),
                    colors = parseColorArray(obj.optJSONArray("colors")),
                    gradient = obj.str("gradient")?.lowercase() ?: "vertical",
                    strokeDp = (obj.flt("stroke") ?: 0f).coerceIn(0f, 8f),
                    strokeColor = parseSkinColor(obj.opt("strokeColor")),
                    glass = glassEnabled,
                    glassBlurDp = glassBlur,
                    widthDp = obj.flt("width")?.coerceIn(16f, 600f),
                    heightDp = obj.flt("height")?.coerceIn(16f, 600f),
                    action = obj.str("action"),
                    toggleKey = obj.str("toggle"),
                    style = style,
                )
            }
            "blur" -> MochySkinBlock.BlurBand(
                radiusDp = (obj.flt("radius") ?: obj.flt("blur") ?: 24f).coerceIn(2f, 60f),
                colors = parseColorArray(obj.optJSONArray("colors")).ifEmpty {
                    listOfNotNull(parseSkinColor(obj.opt("tint")))
                },
                widthDp = obj.flt("width")?.coerceIn(16f, 600f),
                heightDp = (obj.flt("height") ?: 64f).coerceIn(8f, 400f),
                cornerDp = (obj.flt("corner") ?: 0f).coerceIn(0f, 120f),
                style = style,
            )
            "shape" -> MochySkinBlock.ShapeBlock(
                shape = obj.str("shape")?.lowercase() ?: "rect",
                widthDp = obj.flt("width")?.coerceIn(1f, 600f),
                heightDp = (obj.flt("height") ?: 4f).coerceIn(1f, 400f),
                color = parseSkinColor(obj.opt("color")),
                colors = parseColorArray(obj.optJSONArray("colors")),
                cornerDp = (obj.flt("corner") ?: 8f).coerceIn(0f, 200f),
                strokeDp = (obj.flt("stroke") ?: 0f).coerceIn(0f, 12f),
                style = style,
            )
            "path", "vector", "svg" -> {
                val d = obj.str("d")?.take(8000)?.takeIf { it.isNotBlank() && SAFE_SVG.matches(it) }
                    ?: return null
                val vb = obj.str("viewBox")?.trim()?.split(Regex("[\\s,]+"))?.mapNotNull { it.toFloatOrNull() }
                val vbW = if (vb != null && vb.size >= 4) vb[2].coerceAtLeast(1f) else 24f
                val vbH = if (vb != null && vb.size >= 4) vb[3].coerceAtLeast(1f) else 24f
                val size = obj.flt("size")
                MochySkinBlock.VectorPath(
                    pathData = d,
                    viewBoxW = vbW,
                    viewBoxH = vbH,
                    widthDp = (obj.flt("width") ?: size ?: 24f).coerceIn(8f, 400f),
                    heightDp = (obj.flt("height") ?: size ?: 24f).coerceIn(8f, 400f),
                    fill = parseSkinColor(obj.opt("fill") ?: obj.opt("color")),
                    strokeDp = (obj.flt("stroke") ?: 0f).coerceIn(0f, 12f),
                    strokeColor = parseSkinColor(obj.opt("strokeColor")),
                    style = style,
                )
            }
            "shader" -> {
                val file = sanitizeAssetPath(obj.str("shader")) ?: return null
                MochySkinBlock.ShaderBlock(
                    shader = file,
                    uniforms = parseUniforms(obj.optJSONObject("uniforms")),
                    widthDp = obj.flt("width")?.coerceIn(16f, 600f),
                    heightDp = (obj.flt("height") ?: 120f).coerceIn(16f, 500f),
                    cornerDp = (obj.flt("corner") ?: 16f).coerceIn(0f, 120f),
                    fallback = parseSkinColor(obj.opt("fallback")),
                    style = style,
                )
            }
            "bottombar", "deck" -> MochySkinBlock.BottomBar(
                barStyle = obj.str("style")?.lowercase() ?: "pills",
                heightDp = (obj.flt("height") ?: 48f).coerceIn(32f, 120f),
                cornerDp = (obj.flt("corner") ?: 24f).coerceIn(0f, 64f),
                fill = parseSkinColor(obj.opt("fill")),
                glass = obj.bool("glass") ?: true,
                color = parseSkinColor(obj.opt("color")),
                gapDp = (obj.flt("gap") ?: 10f).coerceIn(4f, 32f),
                style = style,
            )
            "queue", "upnext" -> MochySkinBlock.QueueList(
                limit = (obj.flt("limit")?.toInt() ?: 6).coerceIn(1, 20),
                covers = obj.bool("covers") ?: true,
                coverSizeDp = (obj.flt("coverSize") ?: 40f).coerceIn(24f, 72f),
                cornerDp = (obj.flt("corner") ?: 8f).coerceIn(0f, 32f),
                gapDp = (obj.flt("gap") ?: 8f).coerceIn(2f, 24f),
                heightDp = (obj.flt("height") ?: 180f).coerceIn(60f, 480f),
                showNumbers = obj.bool("numbers") ?: false,
                text = parseText(obj),
                artistColor = parseSkinColor(obj.opt("artistColor")),
                style = style,
            )
            "scroll", "scroller" -> MochySkinBlock.ScrollBlock(
                blocks = parseBlockList(obj.optJSONArray("blocks"), styles, depth + 1),
                horizontal = obj.str("direction")?.equals("row", ignoreCase = true) == true,
                gapDp = (obj.flt("gap") ?: 10f).coerceIn(0f, 80f),
                heightDp = obj.flt("height")?.coerceIn(40f, 600f),
                style = style,
            )
            else -> null
        }
    }

    private fun parseBlockStyle(obj: JSONObject): MochyBlockStyle {
        val motions = mutableListOf<MochySkinMotion>()
        when (val anim = obj.opt("animate")) {
            is String -> motions += MochySkinMotion(anim.lowercase())
            is JSONObject -> parseMotion(anim)?.let { motions += it }
            is JSONArray -> {
                for (i in 0 until minOf(anim.length(), 4)) {
                    when (val item = anim.opt(i)) {
                        is String -> motions += MochySkinMotion(item.lowercase())
                        is JSONObject -> parseMotion(item)?.let { motions += it }
                    }
                }
            }
        }
        val enter = when (val ent = obj.opt("enter")) {
            is String -> MochySkinEnter(ent.lowercase())
            is JSONObject -> MochySkinEnter(
                type = ent.str("type")?.lowercase() ?: "fade",
                delayMs = (ent.flt("delay")?.toInt() ?: 0).coerceIn(0, 2000),
                durationMs = (ent.flt("duration")?.toInt() ?: 360).coerceIn(80, 2000),
            )
            else -> null
        }
        val pausedState = obj.optJSONObject("states")?.optJSONObject("@paused")
        return MochyBlockStyle(
            condition = obj.str("when")?.let(::parseCondition),
            opacity = (obj.flt("opacity") ?: 1f).coerceIn(0f, 1f),
            xDp = (obj.flt("x") ?: 0f).coerceIn(-400f, 400f),
            yDp = (obj.flt("y") ?: 0f).coerceIn(-400f, 400f),
            rotateDeg = (obj.flt("rotate") ?: 0f).coerceIn(-180f, 180f),
            scale = (obj.flt("scale") ?: 1f).coerceIn(0.1f, 4f),
            blurDp = (obj.flt("blur") ?: 0f).coerceIn(0f, 40f),
            motions = motions,
            enter = enter,
            pausedScale = pausedState?.flt("scale")?.coerceIn(0.4f, 1.5f),
            pausedAlpha = pausedState?.flt("opacity")?.coerceIn(0f, 1f),
            pausedBlurDp = pausedState?.flt("blur")?.coerceIn(0f, 30f),
            grow = obj.bool("grow") ?: false,
        )
    }

    private fun parseMotion(obj: JSONObject): MochySkinMotion? {
        val type = obj.str("type")?.lowercase() ?: return null
        return MochySkinMotion(
            type = type,
            speed = (obj.flt("speed") ?: 1f).coerceIn(0.1f, 4f),
            amount = (obj.flt("amount") ?: 1f).coerceIn(0f, 3f),
        )
    }

    private fun parseCondition(raw: String): MochySkinCondition? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val neqIdx = trimmed.indexOf("!=")
        if (neqIdx > 0) {
            return MochySkinCondition(
                raw = trimmed,
                negated = true,
                key = trimmed.substring(0, neqIdx).trim(),
                expected = trimmed.substring(neqIdx + 2).trim(),
            )
        }
        val eqIdx = trimmed.indexOf('=')
        if (eqIdx > 0) {
            return MochySkinCondition(
                raw = trimmed,
                negated = false,
                key = trimmed.substring(0, eqIdx).trim(),
                expected = trimmed.substring(eqIdx + 1).trim(),
            )
        }
        val neg = trimmed.startsWith("!")
        val key = if (neg) trimmed.substring(1).trim() else trimmed
        if (key.isEmpty()) return null
        return MochySkinCondition(raw = trimmed, negated = neg, key = key)
    }

    private fun parseText(obj: JSONObject): MochySkinText {
        val weight = when (obj.str("weight")?.lowercase()) {
            "thin" -> FontWeight.Thin
            "light" -> FontWeight.Light
            "normal", "regular" -> FontWeight.Normal
            "medium" -> FontWeight.Medium
            "semibold" -> FontWeight.SemiBold
            "bold" -> FontWeight.Bold
            "black", "extrabold" -> FontWeight.Black
            else -> null
        }
        return MochySkinText(
            sizeSp = obj.flt("size")?.coerceIn(8f, 72f),
            weight = weight,
            color = parseSkinColor(obj.opt("color")),
            lines = (obj.flt("lines")?.toInt() ?: 1).coerceIn(1, 6),
            upper = obj.bool("upper") ?: false,
            align = parseTextAlign(obj.str("align")),
            wrap = obj.bool("wrap") ?: false,
            letterSpacingEm = (obj.flt("spacing") ?: 0f).coerceIn(-0.1f, 0.6f),
        )
    }

    private fun parseCustomise(raw: Any?): Pair<String?, List<String>> {
        return when (raw) {
            is JSONArray -> null to (0 until minOf(raw.length(), 12)).mapNotNull { raw.optString(it).takeIf(String::isNotBlank) }
            is JSONObject -> {
                val title = raw.str("title")?.take(40)
                val arr = raw.optJSONArray("settings")
                val keys = if (arr != null) {
                    (0 until minOf(arr.length(), 12)).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                } else emptyList()
                title to keys
            }
            else -> null to emptyList()
        }
    }

    private fun parseMenuSide(raw: Any?): MochyMenuSide {
        return when (raw) {
            is Boolean -> if (raw) MochyMenuSide.END else MochyMenuSide.HIDDEN
            is String -> when (raw.lowercase()) {
                "start", "left" -> MochyMenuSide.START
                "hidden", "none", "false" -> MochyMenuSide.HIDDEN
                else -> MochyMenuSide.END
            }
            is JSONObject -> when (raw.str("side")?.lowercase()) {
                "start", "left" -> MochyMenuSide.START
                "hidden", "none" -> MochyMenuSide.HIDDEN
                else -> MochyMenuSide.END
            }
            else -> MochyMenuSide.END
        }
    }

    private fun parseColorArray(arr: JSONArray?): List<MochySkinColor> {
        if (arr == null) return emptyList()
        val out = mutableListOf<MochySkinColor>()
        for (i in 0 until minOf(arr.length(), 6)) {
            parseSkinColor(arr.opt(i))?.let { out += it }
        }
        return out
    }

    fun parseSkinColor(raw: Any?): MochySkinColor? {
        val s = (raw as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (s.startsWith("$")) {
            val parts = s.removePrefix("$").split("|", limit = 2)
            val key = parts[0].trim()
            val fallback = parts.getOrNull(1)?.let { parseSkinColor(it) } ?: MochySkinColor.Token("accent")
            return MochySkinColor.Setting(key, fallback)
        }
        val lower = s.lowercase()
        if (lower in setOf("ink", "text", "inksoft", "textsoft", "played", "remaining", "chip", "cover", "accent", "transparent")) {
            return MochySkinColor.Token(lower)
        }
        parseHexColor(s)?.let { return MochySkinColor.Fixed(it) }
        return null
    }

    fun parseHexColor(raw: String): Color? {
        val hex = raw.trim().removePrefix("#")
        val value = hex.toLongOrNull(16) ?: return null
        return when (hex.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            3 -> {
                val r = ((value shr 8) and 0xF) * 17
                val g = ((value shr 4) and 0xF) * 17
                val b = (value and 0xF) * 17
                Color(0xFF000000L or (r shl 16) or (g shl 8) or b)
            }
            else -> null
        }
    }

    private fun parseUniforms(obj: JSONObject?): Map<String, Float> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, Float>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            obj.flt(k)?.let { out[k] = it }
        }
        return out
    }

    private fun parseAspect(raw: Any?): Float {
        return when (raw) {
            is Number -> raw.toFloat().coerceIn(0.25f, 4f)
            is String -> {
                if (raw.contains(":")) {
                    val parts = raw.split(":")
                    val a = parts.getOrNull(0)?.toFloatOrNull() ?: 1f
                    val b = parts.getOrNull(1)?.toFloatOrNull()?.takeIf { it > 0f } ?: 1f
                    (a / b).coerceIn(0.25f, 4f)
                } else {
                    (raw.toFloatOrNull() ?: 1f).coerceIn(0.25f, 4f)
                }
            }
            else -> 1f
        }
    }

    private fun parseAlign(s: String?): MochyAlign = when (s?.lowercase()) {
        "start", "left" -> MochyAlign.START
        "end", "right" -> MochyAlign.END
        else -> MochyAlign.CENTER
    }

    private fun parseTextAlign(s: String?): TextAlign? = when (s?.lowercase()) {
        "start", "left" -> TextAlign.Start
        "center", "centre" -> TextAlign.Center
        "end", "right" -> TextAlign.End
        else -> null
    }

    fun sanitizeAssetPath(raw: String?): String? {
        val s = raw?.trim()?.replace('\\', '/')?.removePrefix("./")?.removePrefix("/")
            ?.takeIf { it.isNotEmpty() && !it.contains("..") }
            ?: return null
        if (s.startsWith("http://") || s.startsWith("https://")) return s
        return if (SAFE_PATH.matches(s)) s else null
    }

    private class BlockFeatureFlags(
        var usesAudio: Boolean = false,
        var usesLyrics: Boolean = false,
        var usesQueue: Boolean = false,
        var usesMotion: Boolean = false,
    )

    private fun scanFeatures(blocks: List<MochySkinBlock>, flags: BlockFeatureFlags) {
        for (b in blocks) {
            if (b.style.motions.isNotEmpty()) flags.usesMotion = true
            when (b) {
                is MochySkinBlock.Cover -> if (b.spin) flags.usesMotion = true
                is MochySkinBlock.Visualizer -> {
                    flags.usesAudio = true
                    flags.usesMotion = true
                }
                is MochySkinBlock.ShaderBlock -> flags.usesMotion = true
                is MochySkinBlock.Lyrics -> flags.usesLyrics = true
                is MochySkinBlock.QueueList -> flags.usesQueue = true
                is MochySkinBlock.Label -> {
                    if (b.template.contains("{line}") || b.template.contains("{nextLine}") || b.template.contains("{prevLine}")) {
                        flags.usesLyrics = true
                    }
                    if (b.template.contains("{next") || b.template.contains("{queue")) {
                        flags.usesQueue = true
                    }
                }
                is MochySkinBlock.RowBlock -> scanFeatures(b.blocks, flags)
                is MochySkinBlock.ColumnBlock -> scanFeatures(b.blocks, flags)
                is MochySkinBlock.StackBlock -> scanFeatures(b.blocks, flags)
                is MochySkinBlock.PanelBox -> scanFeatures(b.blocks, flags)
                is MochySkinBlock.ScrollBlock -> scanFeatures(b.blocks, flags)
                else -> Unit
            }
        }
    }

    private fun JSONObject.str(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = opt(key) ?: return null
        return v.toString()
    }

    private fun JSONObject.flt(key: String): Float? {
        if (!has(key) || isNull(key)) return null
        return when (val v = opt(key)) {
            is Number -> v.toFloat()
            is String -> v.trim().toFloatOrNull()
            else -> null
        }
    }

    private fun JSONObject.bool(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return when (val v = opt(key)) {
            is Boolean -> v
            is String -> when (v.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> null
            }
            is Number -> v.toInt() != 0
            else -> null
        }
    }
}
