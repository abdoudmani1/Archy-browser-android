package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.model.InstalledExtension
import com.example.model.StoreAddonItem
import com.example.model.UserAgentMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

data class ExtensionCache(
    val installedExtensions: List<InstalledExtension> = emptyList(),
    val anyEnabledAdblockExt: Boolean = false,
    val extraFilterDomains: Set<String> = emptySet(),
    val customJs: String = "",
    val customCss: String = "",
)

class ExtensionEngine(context: Context) {

    private val appContext = context.applicationContext
    val extensionsDir = File(appContext.filesDir, "extensions").apply { mkdirs() }
    val storageDir = File(appContext.filesDir, "ext_storage").apply { mkdirs() }

    fun defaultShieldDataUri(): String {
        val svg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'>" +
            "<path fill='#800000' d='M32 4L8 14v18c0 16.5 10.2 31.3 24 36 13.8-4.7 24-19.5 24-36V14L32 4z'/>" +
            "<text x='32' y='41' font-family='system-ui,sans-serif' font-size='22' font-weight='bold' fill='#ffffff' text-anchor='middle'>uO</text>" +
            "</svg>"
        val b64 = Base64.encodeToString(svg.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        return "data:image/svg+xml;base64,$b64"
    }

    suspend fun fetchStoreAddons(query: String?): Result<List<StoreAddonItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = if (query.isNullOrBlank()) {
                "https://addons.mozilla.org/api/v5/addons/search/?app=firefox&type=extension&sort=users&page_size=18"
            } else {
                val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
                "https://addons.mozilla.org/api/v5/addons/search/?app=firefox&type=extension&page_size=18&q=$encoded"
            }
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", UserAgentMode.FIREFOX.userAgent ?: "ArchyBrowser/1.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("HTTP ${conn.responseCode} from addons.mozilla.org")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val results = root.optJSONArray("results") ?: JSONArray()
                buildList {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val rawSlug = item.optString("slug", "addon")
                        val slug = rawSlug.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        val xpiUrl = item.optJSONObject("current_version")
                            ?.optJSONObject("file")
                            ?.optString("url", "")
                            .orEmpty()
                        if (xpiUrl.isBlank()) continue
                        val title = getLocalizedJsonText(item.opt("name")).ifBlank { slug }
                        val summary = getLocalizedJsonText(item.opt("summary")).ifBlank { "Firefox WebExtension" }
                        val authors = item.optJSONArray("authors")
                        val author = authors?.optJSONObject(0)?.optString("name", "Firefox Developer")
                            ?.takeIf { it.isNotBlank() } ?: "Firefox Developer"
                        val iconUrl = item.optString("icon_url", "")
                        val users = item.optLong("average_daily_users", 0L)
                        add(
                            StoreAddonItem(
                                slug = slug,
                                name = title,
                                summary = summary,
                                author = author,
                                iconUrl = iconUrl,
                                xpiUrl = xpiUrl,
                                averageDailyUsers = users,
                            ),
                        )
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun installXpiFromUrl(slugHint: String, url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanSlug = slugHint.map { c ->
                if (c.isLetterOrDigit() || c == '-' || c == '_') c else '_'
            }.joinToString("")
            val folderName = if (cleanSlug.trim('_').isEmpty()) {
                url.substringAfterLast('/')
                    .substringBefore('?')
                    .removeSuffix(".xpi")
                    .replace('.', '_')
                    .ifBlank { "firefox_addon" }
            } else {
                cleanSlug
            }

            extensionsDir.mkdirs()
            val targetDir = File(extensionsDir, folderName)
            val tmpXpi = File(extensionsDir, ".tmp_$folderName.xpi")

            try {
                downloadWithRedirects(url, tmpXpi)
                if (targetDir.exists()) {
                    targetDir.deleteRecursively()
                }
                targetDir.mkdirs()
                FileInputStream(tmpXpi).use { fis ->
                    unzipStream(fis, targetDir)
                }
            } finally {
                tmpXpi.delete()
            }
            folderName
        }
    }

    suspend fun importLocalUri(uri: Uri, displayNameHint: String?): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            extensionsDir.mkdirs()
            val rawName = displayNameHint?.trim()?.takeIf { it.isNotEmpty() }
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "extension_${System.currentTimeMillis()}.xpi"
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val lower = safeName.lowercase(Locale.US)

            appContext.contentResolver.openInputStream(uri)?.use { input ->
                when {
                    lower.endsWith(".xpi") || lower.endsWith(".zip") -> {
                        val folderName = safeName.substringBeforeLast('.').ifBlank { "imported_addon" }
                        val targetDir = File(extensionsDir, folderName)
                        if (targetDir.exists()) targetDir.deleteRecursively()
                        targetDir.mkdirs()
                        unzipStream(input, targetDir)
                        folderName
                    }
                    lower.endsWith(".js") || lower.endsWith(".css") -> {
                        val targetFile = File(extensionsDir, safeName)
                        FileOutputStream(targetFile).use { out ->
                            input.copyTo(out)
                        }
                        safeName
                    }
                    else -> error("Unsupported file type. Select .xpi, .js, or .css")
                }
            } ?: error("Unable to open selected file")
        }
    }

    fun removeExtension(id: String): Boolean {
        val clean = id.replace("/", "").replace("..", "")
        if (clean.isBlank()) return false
        val target = File(extensionsDir, clean)
        return if (target.exists()) {
            target.deleteRecursively()
        } else {
            false
        }
    }

    fun rebuildCache(disabledExtensions: Set<String>): ExtensionCache {
        unpackLocalXpiFiles()

        val extList = mutableListOf<InstalledExtension>()
        val customJs = StringBuilder()
        val customCss = StringBuilder()
        val extraFilterDomains = HashSet<String>()

        val entries = extensionsDir.listFiles()?.sortedBy { it.name.lowercase(Locale.US) } ?: emptyList()
        for (path in entries) {
            val fname = path.name
            if (fname.startsWith(".")) continue
            val isEnabled = !disabledExtensions.contains(fname)

            if (path.isDirectory) {
                val pkgDomains = HashSet<String>()
                val pkg = loadWebExtensionPackage(path, fname, pkgDomains)
                extList.add(
                    InstalledExtension(
                        id = fname,
                        displayName = pkg.displayName,
                        description = pkg.description,
                        version = pkg.version,
                        kind = "Firefox Extension (.xpi)",
                        enabled = isEnabled,
                        iconDataUri = pkg.iconDataUri,
                        popupRelPath = pkg.popupRelPath,
                        optionsRelPath = pkg.optionsRelPath,
                    ),
                )
                if (isEnabled) {
                    val lowerId = fname.lowercase(Locale.US)
                    if (!lowerId.contains("ublock") && pkg.jsOut.isNotBlank()) {
                        val safeId = fname.replace("\"", "")
                        customJs.append(
                            """
                            (function(browser, chrome){try{
                            ${pkg.jsOut}
                            }catch(e){}})(
                                window.__archyCreateExtAPI ? window.__archyCreateExtAPI("$safeId") : window.browser,
                                window.__archyCreateExtAPI ? window.__archyCreateExtAPI("$safeId") : window.chrome
                            );
                            """.trimIndent(),
                        ).append('\n')
                    }
                    if (pkg.cssOut.isNotBlank()) {
                        customCss.append(pkg.cssOut).append('\n')
                    }
                    extraFilterDomains.addAll(pkgDomains)
                }
            } else if (path.isFile) {
                val ext = path.extension.lowercase(Locale.US)
                if (ext == "js") {
                    extList.add(
                        InstalledExtension(
                            id = fname,
                            displayName = fname,
                            description = "Custom UserScript",
                            version = "1.0",
                            kind = "UserScript (.js)",
                            enabled = isEnabled,
                            iconDataUri = defaultShieldDataUri(),
                        ),
                    )
                    if (isEnabled) {
                        val content = runCatching { path.readText() }.getOrDefault("")
                        if (content.isNotBlank()) {
                            customJs.append("(function(){try{\n$content\n}catch(e){}})();\n")
                        }
                    }
                } else if (ext == "css") {
                    extList.add(
                        InstalledExtension(
                            id = fname,
                            displayName = fname,
                            description = "Custom UserStyle",
                            version = "1.0",
                            kind = "UserStyle (.css)",
                            enabled = isEnabled,
                            iconDataUri = defaultShieldDataUri(),
                        ),
                    )
                    if (isEnabled) {
                        val content = runCatching { path.readText() }.getOrDefault("")
                        if (content.isNotBlank()) {
                            customCss.append(content).append('\n')
                        }
                    }
                }
            }
        }

        val anyEnabledAdblock = extList.any { ext ->
            ext.enabled && (
                ext.id.lowercase(Locale.US).contains("ublock") ||
                    ext.id.lowercase(Locale.US).contains("adblock") ||
                    ext.id.lowercase(Locale.US).contains("adguard") ||
                    ext.displayName.lowercase(Locale.US).contains("ublock") ||
                    ext.displayName.lowercase(Locale.US).contains("adblock")
                )
        }

        return ExtensionCache(
            installedExtensions = extList,
            anyEnabledAdblockExt = anyEnabledAdblock,
            extraFilterDomains = extraFilterDomains.take(12_000).toSet(),
            customJs = customJs.toString(),
            customCss = customCss.toString(),
        )
    }

    private fun unpackLocalXpiFiles() {
        val files = extensionsDir.listFiles() ?: return
        for (file in files) {
            if (file.isFile && file.extension.equals("xpi", ignoreCase = true) && !file.name.startsWith(".")) {
                val outDir = File(extensionsDir, file.nameWithoutExtension)
                runCatching {
                    outDir.mkdirs()
                    FileInputStream(file).use { fis -> unzipStream(fis, outDir) }
                    file.delete()
                }
            }
        }
    }

    private data class LoadedWebExtPackage(
        val displayName: String,
        val description: String,
        val version: String,
        val jsOut: String,
        val cssOut: String,
        val iconDataUri: String,
        val popupRelPath: String?,
        val optionsRelPath: String?,
    )

    private fun loadWebExtensionPackage(
        dir: File,
        defaultName: String,
        filterDomainsOut: MutableSet<String>,
    ): LoadedWebExtPackage {
        var displayName = defaultName
        var description = "Active WebExtension content filter and script engine."
        var version = "1.0"
        val jsOut = StringBuilder()
        val cssOut = StringBuilder()
        var iconFile: File? = null
        var optionsRel: String? = null
        var popupRel: String? = null

        collectExtensionFilterDomains(dir, filterDomainsOut)

        val manifestFile = File(dir, "manifest.json")
        if (manifestFile.isFile) {
            val manifestRaw = runCatching { manifestFile.readText() }.getOrDefault("")
            val manifestJson = runCatching { JSONObject(manifestRaw) }.getOrNull()
            val localeMessages = loadLocaleMessages(dir)

            val rawName = manifestJson?.optString("name", "")?.takeIf { it.isNotBlank() }
            val resolvedName = resolveMsg(rawName, localeMessages)
            if (!resolvedName.isNullOrBlank() && !resolvedName.startsWith("__MSG_")) {
                displayName = resolvedName
            }
            if (displayName.startsWith("__MSG_") || displayName == defaultName) {
                val shortName = resolveMsg(
                    manifestJson?.optString("short_name", "")?.takeIf { it.isNotBlank() },
                    localeMessages,
                )
                if (!shortName.isNullOrBlank() && !shortName.startsWith("__MSG_")) {
                    displayName = shortName
                }
            }

            manifestJson?.optString("version", "")?.takeIf { it.isNotBlank() }?.let {
                version = it
            }

            val rawDesc = manifestJson?.optString("description", "")?.takeIf { it.isNotBlank() }
            val resolvedDesc = resolveMsg(rawDesc, localeMessages)
            if (!resolvedDesc.isNullOrBlank() && !resolvedDesc.startsWith("__MSG_")) {
                description = resolvedDesc
            }

            iconFile = findExtensionIconFile(dir, manifestJson)
            optionsRel = findExtensionOptionsRel(dir, manifestJson)
            popupRel = findExtensionPopupRel(dir, manifestJson)

            val contentScripts = manifestJson?.optJSONArray("content_scripts")
            if (contentScripts != null) {
                val seenJs = LinkedHashSet<String>()
                val seenCss = LinkedHashSet<String>()
                for (i in 0 until contentScripts.length()) {
                    val cs = contentScripts.optJSONObject(i) ?: continue
                    val jsArr = cs.optJSONArray("js")
                    if (jsArr != null) {
                        for (j in 0 until jsArr.length()) {
                            val rel = jsArr.optString(j, "").trimStart('/')
                            if (rel.isNotBlank() && seenJs.add(rel)) {
                                val fullPath = File(dir, rel)
                                if (fullPath.isFile) {
                                    val code = runCatching { fullPath.readText() }.getOrDefault("")
                                    if (code.isNotBlank()) {
                                        jsOut.append("(function(){try{\n$code\n}catch(e){}})();\n")
                                    }
                                }
                            }
                        }
                    }
                    val cssArr = cs.optJSONArray("css")
                    if (cssArr != null) {
                        for (j in 0 until cssArr.length()) {
                            val rel = cssArr.optString(j, "").trimStart('/')
                            if (rel.isNotBlank() && seenCss.add(rel)) {
                                val fullPath = File(dir, rel)
                                if (fullPath.isFile) {
                                    val style = runCatching { fullPath.readText() }.getOrDefault("")
                                    if (style.isNotBlank()) {
                                        cssOut.append(style).append('\n')
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            iconFile = findExtensionIconFile(dir, null)
        }

        if (jsOut.isEmpty() && cssOut.isEmpty()) {
            collectFilesFallback(dir, jsOut, cssOut)
        }

        val iconDataUri = iconFile?.let { fileToDataUri(it) } ?: defaultShieldDataUri()

        return LoadedWebExtPackage(
            displayName = displayName,
            description = description,
            version = version,
            jsOut = jsOut.toString(),
            cssOut = cssOut.toString(),
            iconDataUri = iconDataUri,
            popupRelPath = popupRel,
            optionsRelPath = optionsRel,
        )
    }

    private fun loadLocaleMessages(dir: File): JSONObject? {
        for (loc in listOf("en", "en_US", "en_GB")) {
            val f = File(dir, "_locales/$loc/messages.json")
            if (f.isFile) {
                return runCatching { JSONObject(f.readText()) }.getOrNull()
            }
        }
        return null
    }

    private fun resolveMsg(value: String?, messages: JSONObject?): String? {
        if (value.isNullOrBlank()) return value
        if (!value.startsWith("__MSG_") || !value.endsWith("__") || messages == null) {
            return value
        }
        val key = value.removePrefix("__MSG_").removeSuffix("__")
        val entry = messages.optJSONObject(key)
            ?: messages.optJSONObject(key.lowercase(Locale.US))
        return entry?.optString("message", value)?.takeIf { it.isNotBlank() } ?: value
    }

    private fun findExtensionIconFile(dir: File, manifest: JSONObject?): File? {
        if (manifest != null) {
            val iconsObj = manifest.optJSONObject("icons")
            val actionIconObj = manifest.optJSONObject("browser_action")?.opt("default_icon")
                ?: manifest.optJSONObject("action")?.opt("default_icon")
                ?: manifest.optJSONObject("page_action")?.opt("default_icon")

            for (obj in listOfNotNull(iconsObj, actionIconObj as? JSONObject)) {
                for (key in listOf("64", "48", "128", "96", "32", "16")) {
                    val rel = obj.optString(key, "").trimStart('/')
                    if (rel.isNotBlank()) {
                        val candidate = File(dir, rel)
                        if (candidate.isFile) return candidate
                    }
                }
            }
            if (actionIconObj is String && actionIconObj.isNotBlank()) {
                val candidate = File(dir, actionIconObj.trimStart('/'))
                if (candidate.isFile) return candidate
            }
        }

        val commonIcons = listOf(
            "img/icon_64.png", "img/icon_128.png", "img/icon_48.png", "img/icon_32.png", "img/icon_16.png",
            "img/ublock.svg", "icons/icon-64.png", "icons/icon-48.png", "icons/icon-128.png",
            "icons/64.png", "icons/48.png", "icons/128.png", "icons/icon.png", "icons/icon.svg",
            "icon.png", "icon64.png", "icon48.png", "icon128.png", "logo.png",
        )
        for (rel in commonIcons) {
            val candidate = File(dir, rel)
            if (candidate.isFile) return candidate
        }

        for (sub in listOf(dir, File(dir, "img"), File(dir, "icons"), File(dir, "images"))) {
            val match = sub.listFiles()?.firstOrNull { f ->
                f.isFile && (f.extension.equals("png", true) || f.extension.equals("svg", true))
            }
            if (match != null) return match
        }
        return null
    }

    private fun findExtensionOptionsRel(dir: File, manifest: JSONObject?): String? {
        val optionsPage = manifest?.optString("options_page", "")?.trimStart('/')
        if (!optionsPage.isNullOrBlank() && File(dir, optionsPage).isFile) {
            return optionsPage
        }
        val optionsUiPage = manifest?.optJSONObject("options_ui")?.optString("page", "")?.trimStart('/')
        if (!optionsUiPage.isNullOrBlank() && File(dir, optionsUiPage).isFile) {
            return optionsUiPage
        }
        for (rel in listOf("dashboard.html", "options.html", "html/options.html", "settings.html", "options/options.html")) {
            if (File(dir, rel).isFile) return rel
        }
        return null
    }

    private fun findExtensionPopupRel(dir: File, manifest: JSONObject?): String? {
        val popup = manifest?.optJSONObject("browser_action")?.optString("default_popup", "")
            ?.takeIf { it.isNotBlank() }
            ?: manifest?.optJSONObject("action")?.optString("default_popup", "")?.takeIf { it.isNotBlank() }
            ?: manifest?.optJSONObject("page_action")?.optString("default_popup", "")?.takeIf { it.isNotBlank() }
        if (!popup.isNullOrBlank()) {
            val clean = popup.trimStart('/')
            if (File(dir, clean).isFile) return clean
        }
        for (rel in listOf("popup.html", "html/popup.html", "popup/popup.html", "browser_action/popup.html")) {
            if (File(dir, rel).isFile) return rel
        }
        return null
    }

    private fun collectExtensionFilterDomains(dir: File, domainsOut: MutableSet<String>) {
        if (domainsOut.size >= 12_000) return
        val entries = dir.listFiles() ?: return
        for (path in entries) {
            if (domainsOut.size >= 12_000) break
            if (path.isDirectory) {
                collectExtensionFilterDomains(path, domainsOut)
            } else if (path.isFile && path.extension.equals("txt", ignoreCase = true)) {
                runCatching {
                    path.forEachLine { raw ->
                        if (domainsOut.size >= 12_000) return@forEachLine
                        val l = raw.trim()
                        if (l.isEmpty() || l.startsWith('!') || l.startsWith('#') ||
                            l.startsWith('[') || l.startsWith("@@")
                        ) {
                            return@forEachLine
                        }
                        if (l.startsWith("||")) {
                            val rest = l.removePrefix("||")
                            val caretIdx = rest.indexOf('^')
                            if (caretIdx > 0) {
                                val afterCaret = rest.substring(caretIdx + 1).trim()
                                if (afterCaret.isEmpty()) {
                                    val host = rest.substring(0, caretIdx).trim().lowercase(Locale.US)
                                    if (AdShieldEngine.isValidFilterHostname(host)) {
                                        domainsOut.add(host)
                                    }
                                }
                            }
                        } else if (l.startsWith("0.0.0.0 ") || l.startsWith("127.0.0.1 ")) {
                            val rest = l.substringAfter(' ').trim()
                            val host = rest.split(Regex("\\s+")).firstOrNull()?.lowercase(Locale.US).orEmpty()
                            if (host != "0.0.0.0" && host != "localhost" &&
                                AdShieldEngine.isValidFilterHostname(host)
                            ) {
                                domainsOut.add(host)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun collectFilesFallback(dir: File, jsOut: StringBuilder, cssOut: StringBuilder) {
        val entries = dir.listFiles() ?: return
        for (path in entries) {
            if (path.isDirectory) {
                collectFilesFallback(path, jsOut, cssOut)
            } else if (path.isFile) {
                val fname = path.name.lowercase(Locale.US)
                if (fname.contains("background") ||
                    fname.contains("options") ||
                    fname.contains("popup") ||
                    fname.contains("worker") ||
                    fname.contains("dashboard")
                ) {
                    continue
                }
                when (path.extension.lowercase(Locale.US)) {
                    "js" -> {
                        val content = runCatching { path.readText() }.getOrDefault("")
                        if (content.isNotBlank()) {
                            jsOut.append("(function(){try{\n$content\n}catch(e){}})();\n")
                        }
                    }
                    "css" -> {
                        val content = runCatching { path.readText() }.getOrDefault("")
                        if (content.isNotBlank()) {
                            cssOut.append(content).append('\n')
                        }
                    }
                }
            }
        }
    }

    private fun fileToDataUri(file: File): String? {
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
        val mime = when (file.extension.lowercase(Locale.US)) {
            "svg" -> "image/svg+xml"
            "jpg", "jpeg" -> "image/jpeg"
            else -> "image/png"
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:$mime;base64,$b64"
    }

    private fun downloadWithRedirects(rawUrl: String, dest: File) {
        var currentUrl = rawUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 25_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", UserAgentMode.FIREFOX.userAgent ?: "ArchyBrowser/1.0")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) error("Redirect without location")
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects++
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                error("Failed to download .xpi (HTTP $code)")
            }
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { out ->
                    input.copyTo(out)
                }
            }
            conn.disconnect()
            return
        }
        error("Too many redirects while downloading .xpi")
    }

    private fun unzipStream(input: InputStream, targetDir: File) {
        val targetCanonical = targetDir.canonicalPath
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                val outCanonical = outFile.canonicalPath
                if (outCanonical.startsWith(targetCanonical + File.separator) || outCanonical == targetCanonical) {
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun getLocalizedJsonText(raw: Any?): String {
        return when (raw) {
            is String -> raw
            is JSONObject -> {
                raw.optString("en-US", "").takeIf { it.isNotBlank() }
                    ?: raw.keys().asSequence().firstOrNull()?.let { raw.optString(it, "") }.orEmpty()
            }
            else -> ""
        }
    }

    companion object {
        // Ported from Archy Rust webext_polyfill.js with ArchyBridge support for Android WebView
        const val WEBEXT_POLYFILL_JS = """
(function() {
    if (window.__archyPolyfillInstalled) return;
    window.__archyPolyfillInstalled = true;
    const extPort = window.__archyExtServerPort || 0;
    const extBase = extPort ? ('http://127.0.0.1:' + extPort) : '';

    function dispatchArchyCmd(cmd) {
        try {
            if (window.ArchyBridge && typeof window.ArchyBridge.handleCommand === 'function') {
                window.ArchyBridge.handleCommand(cmd);
                return;
            }
        } catch(e) {}
        try {
            if (window.top && window.top !== window) {
                window.top.document.title = cmd;
            } else {
                const prev = document.title || '';
                document.title = cmd;
                setTimeout(function() {
                    if (document.title && document.title.startsWith('ARCHY_')) {
                        document.title = prev;
                    }
                }, 40);
            }
        } catch(e) {}
    }

    function syncGet(extId, area) {
        if (!extBase) return {};
        try {
            const xhr = new XMLHttpRequest();
            xhr.open('GET', extBase + '/__archy_api/storage?ext=' + encodeURIComponent(extId) + '&area=' + encodeURIComponent(area), false);
            xhr.send(null);
            if (xhr.status === 200 && xhr.responseText) {
                return JSON.parse(xhr.responseText);
            }
        } catch(e) {}
        return {};
    }

    function syncSet(extId, area, items) {
        if (!extBase) return;
        try {
            const xhr = new XMLHttpRequest();
            xhr.open('POST', extBase + '/__archy_api/storage?ext=' + encodeURIComponent(extId) + '&area=' + encodeURIComponent(area), false);
            xhr.setRequestHeader('Content-Type', 'application/json');
            xhr.send(JSON.stringify(items || {}));
        } catch(e) {}
    }

    function syncRemove(extId, area, keys) {
        if (!extBase) return;
        try {
            const list = Array.isArray(keys) ? keys : [keys];
            const xhr = new XMLHttpRequest();
            xhr.open('POST', extBase + '/__archy_api/storage_remove?ext=' + encodeURIComponent(extId) + '&area=' + encodeURIComponent(area), false);
            xhr.setRequestHeader('Content-Type', 'application/json');
            xhr.send(JSON.stringify(list));
        } catch(e) {}
    }

    function syncClear(extId, area) {
        if (!extBase) return;
        try {
            const xhr = new XMLHttpRequest();
            xhr.open('POST', extBase + '/__archy_api/storage_clear?ext=' + encodeURIComponent(extId) + '&area=' + encodeURIComponent(area), false);
            xhr.send(null);
        } catch(e) {}
    }

    function detectExtId() {
        if (window.__archyCurrentExtId) return window.__archyCurrentExtId;
        const m = location.pathname.match(/^\/ext\/([^\/]+)\//);
        if (m && m[1]) return decodeURIComponent(m[1]);
        return 'shared';
    }

    if (location.pathname.startsWith('/ext/')) {
        document.addEventListener('DOMContentLoaded', function() {
            try {
                const bg = getComputedStyle(document.body).backgroundColor;
                if (!bg || bg === 'rgba(0, 0, 0, 0)' || bg === 'transparent' || bg === 'rgb(255, 255, 255)') {
                    document.documentElement.style.backgroundColor = '#181825';
                    document.body.style.backgroundColor = '#181825';
                    document.body.style.color = '#cdd6f4';
                }
            } catch(e) {}
        });
    }

    const changeListeners = [];
    const messageListeners = [];

    function makeStorageArea(area) {
        return {
            get: function(keys, cb) {
                const extId = detectExtId();
                const store = syncGet(extId, area);
                let res = {};
                if (keys === null || keys === undefined) {
                    res = store;
                } else if (typeof keys === 'string') {
                    if (keys in store) res[keys] = store[keys];
                } else if (Array.isArray(keys)) {
                    keys.forEach(k => { if (k in store) res[k] = store[k]; });
                } else if (typeof keys === 'object') {
                    Object.keys(keys).forEach(k => {
                        res[k] = (k in store) ? store[k] : keys[k];
                    });
                }
                if (typeof cb === 'function') setTimeout(() => cb(res), 0);
                return Promise.resolve(res);
            },
            set: function(items, cb) {
                const extId = detectExtId();
                const oldStore = syncGet(extId, area);
                syncSet(extId, area, items);
                const changes = {};
                Object.keys(items || {}).forEach(k => {
                    changes[k] = { oldValue: oldStore[k], newValue: items[k] };
                });
                changeListeners.forEach(fn => { try { fn(changes, area); } catch(e) {} });
                if (typeof cb === 'function') setTimeout(cb, 0);
                return Promise.resolve();
            },
            remove: function(keys, cb) {
                const extId = detectExtId();
                syncRemove(extId, area, keys);
                if (typeof cb === 'function') setTimeout(cb, 0);
                return Promise.resolve();
            },
            clear: function(cb) {
                const extId = detectExtId();
                syncClear(extId, area);
                if (typeof cb === 'function') setTimeout(cb, 0);
                return Promise.resolve();
            },
            getBytesInUse: function(keys, cb) {
                if (typeof cb === 'function') setTimeout(() => cb(0), 0);
                return Promise.resolve(0);
            }
        };
    }

    const makeEvent = (list) => ({
        addListener: function(fn) { if (typeof fn === 'function' && !list.includes(fn)) list.push(fn); },
        removeListener: function(fn) { const i = list.indexOf(fn); if (i !== -1) list.splice(i, 1); },
        hasListener: function(fn) { return list.includes(fn); }
    });

    const api = {
        storage: {
            local: makeStorageArea('local'),
            sync: makeStorageArea('sync'),
            managed: makeStorageArea('managed'),
            session: makeStorageArea('session'),
            onChanged: makeEvent(changeListeners)
        },
        runtime: {
            id: detectExtId(),
            lastError: null,
            getManifest: function() {
                const extId = detectExtId();
                if (extBase && extId !== 'shared') {
                    try {
                        const xhr = new XMLHttpRequest();
                        xhr.open('GET', extBase + '/ext/' + encodeURIComponent(extId) + '/manifest.json', false);
                        xhr.send(null);
                        if (xhr.status === 200) return JSON.parse(xhr.responseText);
                    } catch(e) {}
                }
                return { manifest_version: 2, name: 'Archy Extension', version: '1.0' };
            },
            getURL: function(path) {
                const extId = detectExtId();
                const clean = String(path || '').replace(/^\/+/, '');
                if (extBase && extId !== 'shared') {
                    return extBase + '/ext/' + encodeURIComponent(extId) + '/' + clean;
                }
                return clean;
            },
            sendMessage: function(extIdOrMsg, msgOrCb, maybeCb) {
                let msg = extIdOrMsg;
                let cb = typeof msgOrCb === 'function' ? msgOrCb : maybeCb;
                if (typeof extIdOrMsg === 'string' && msgOrCb && typeof msgOrCb !== 'function') {
                    msg = msgOrCb;
                }
                let reply = {};
                messageListeners.forEach(fn => {
                    try {
                        fn(msg, { id: detectExtId() }, function(r) { reply = r; });
                    } catch(e) {}
                });
                if (typeof cb === 'function') setTimeout(() => cb(reply), 0);
                return Promise.resolve(reply);
            },
            onMessage: makeEvent(messageListeners),
            onInstalled: makeEvent([]),
            onStartup: makeEvent([]),
            openOptionsPage: function(cb) {
                const extId = detectExtId();
                if (extId !== 'shared') {
                    dispatchArchyCmd('ARCHY_CMD:nav_ext_options:' + extId);
                }
                if (typeof cb === 'function') setTimeout(cb, 0);
                return Promise.resolve();
            },
            connect: function() {
                return {
                    postMessage: function() {},
                    onMessage: makeEvent([]),
                    onDisconnect: makeEvent([]),
                    disconnect: function() {}
                };
            }
        },
        tabs: {
            query: function(queryInfo, cb) {
                const activeUrl = window.__archyActiveTabUrl || location.href || 'archy://start';
                const tabs = [{
                    id: 1,
                    index: 0,
                    windowId: 1,
                    active: true,
                    highlighted: true,
                    url: activeUrl,
                    title: document.title || 'Active Tab'
                }];
                if (typeof cb === 'function') setTimeout(() => cb(tabs), 0);
                return Promise.resolve(tabs);
            },
            create: function(createProps, cb) {
                const u = createProps && createProps.url ? createProps.url : 'archy://start';
                dispatchArchyCmd('ARCHY_CMD:open_new_tab:' + u);
                const tab = { id: 2, url: u, active: true };
                if (typeof cb === 'function') setTimeout(() => cb(tab), 0);
                return Promise.resolve(tab);
            },
            update: function(tabIdOrProps, maybeProps, cb) {
                const props = typeof tabIdOrProps === 'object' ? tabIdOrProps : (maybeProps || {});
                const callback = typeof maybeProps === 'function' ? maybeProps : cb;
                if (props.url) {
                    dispatchArchyCmd('ARCHY_CMD:navigate_active:' + props.url);
                }
                if (typeof callback === 'function') setTimeout(() => callback({ id: 1 }), 0);
                return Promise.resolve({ id: 1 });
            },
            sendMessage: function(tabId, msg, cb) {
                if (typeof cb === 'function') setTimeout(() => cb({}), 0);
                return Promise.resolve({});
            },
            executeScript: function(tabId, details, cb) {
                if (typeof cb === 'function') setTimeout(() => cb([]), 0);
                return Promise.resolve([]);
            },
            captureVisibleTab: function(windowIdOrOpts, maybeOpts, cb) {
                const callback = typeof windowIdOrOpts === 'function' ? windowIdOrOpts : (typeof maybeOpts === 'function' ? maybeOpts : cb);
                if (typeof callback === 'function') setTimeout(() => callback(''), 0);
                return Promise.resolve('');
            },
            onUpdated: makeEvent([]),
            onActivated: makeEvent([])
        },
        i18n: (function() {
            let cache = null;
            function loadMessages() {
                if (cache !== null) return cache;
                cache = {};
                const extId = detectExtId();
                if (!extBase || extId === 'shared') return cache;
                for (const loc of ['en', 'en_US', 'fr']) {
                    try {
                        const xhr = new XMLHttpRequest();
                        xhr.open('GET', extBase + '/ext/' + encodeURIComponent(extId) + '/_locales/' + loc + '/messages.json', false);
                        xhr.send(null);
                        if (xhr.status === 200 && xhr.responseText) {
                            cache = JSON.parse(xhr.responseText);
                            break;
                        }
                    } catch(e) {}
                }
                return cache;
            }
            return {
                getMessage: function(key, subs) {
                    const cleanKey = String(key || '').replace(/^__MSG_|__$/g, '');
                    const msgs = loadMessages();
                    const entry = msgs[cleanKey] || msgs[cleanKey.toLowerCase()];
                    if (entry && entry.message) return entry.message;
                    return cleanKey.replace(/_/g, ' ');
                },
                getUILanguage: function() { return navigator.language || 'en-US'; },
                getAcceptLanguages: function(cb) {
                    const langs = [navigator.language || 'en-US'];
                    if (typeof cb === 'function') setTimeout(() => cb(langs), 0);
                    return Promise.resolve(langs);
                }
            };
        })(),
        extension: {
            getURL: function(path) { return api.runtime.getURL(path); },
            inIncognitoContext: false
        },
        permissions: {
            contains: function(p, cb) { if (cb) cb(true); return Promise.resolve(true); },
            request: function(p, cb) { if (cb) cb(true); return Promise.resolve(true); }
        }
    };

    window.__archyCreateExtAPI = function(scopedExtId) {
        const id = scopedExtId || detectExtId();
        const makeScopedArea = (area) => ({
            get: function(keys, cb) {
                const store = syncGet(id, area);
                let res = {};
                if (keys === null || keys === undefined) { res = store; }
                else if (typeof keys === 'string') { if (keys in store) res[keys] = store[keys]; }
                else if (Array.isArray(keys)) { keys.forEach(k => { if (k in store) res[k] = store[k]; }); }
                else if (typeof keys === 'object') { Object.keys(keys).forEach(k => { res[k] = (k in store) ? store[k] : keys[k]; }); }
                if (typeof cb === 'function') setTimeout(() => cb(res), 0);
                return Promise.resolve(res);
            },
            set: function(items, cb) {
                const oldStore = syncGet(id, area);
                syncSet(id, area, items);
                const changes = {};
                Object.keys(items || {}).forEach(k => { changes[k] = { oldValue: oldStore[k], newValue: items[k] }; });
                changeListeners.forEach(fn => { try { fn(changes, area); } catch(e) {} });
                if (typeof cb === 'function') setTimeout(cb, 0);
                return Promise.resolve();
            },
            remove: function(keys, cb) { syncRemove(id, area, keys); if (typeof cb === 'function') setTimeout(cb, 0); return Promise.resolve(); },
            clear: function(cb) { syncClear(id, area); if (typeof cb === 'function') setTimeout(cb, 0); return Promise.resolve(); },
            getBytesInUse: function(keys, cb) { if (typeof cb === 'function') setTimeout(() => cb(0), 0); return Promise.resolve(0); }
        });
        return Object.assign({}, api, {
            storage: {
                local: makeScopedArea('local'),
                sync: makeScopedArea('sync'),
                managed: makeScopedArea('managed'),
                session: makeScopedArea('session'),
                onChanged: api.storage.onChanged
            },
            runtime: Object.assign({}, api.runtime, {
                id: id,
                getURL: function(path) {
                    const clean = String(path || '').replace(/^\/+/, '');
                    return extBase ? (extBase + '/ext/' + encodeURIComponent(id) + '/' + clean) : clean;
                }
            })
        });
    };

    window.browser = api;
    window.chrome = api;
})();
        """
    }
}
