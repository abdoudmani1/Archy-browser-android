package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdShieldEngine
import com.example.data.BrowserPreferencesRepository
import com.example.data.ExtensionEngine
import com.example.data.ExtensionLocalServer
import com.example.data.RamMonitor
import com.example.data.UrlUtils
import com.example.model.ArchyInternalUrls
import com.example.model.BookmarkEntry
import com.example.model.BrowserSettings
import com.example.model.DownloadEntry
import com.example.model.HistoryEntry
import com.example.model.MemoryProfile
import com.example.model.RamTelemetry
import com.example.model.SearchEngine
import com.example.model.UserAgentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchyBrowserUnitTest {

    @Test
    fun `ad shield blocks ad domains and scripts unless whitelisted or safe core host`() {
        assertTrue(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
        assertTrue(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://cdn.example.com/static/prebid.js",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
        assertTrue(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://analytics.taboola.com/lib/trc.js",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
        assertTrue(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://metrics.icloud.com/collect",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
        // Whitelisted page bypasses blocker
        assertFalse(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = setOf("news.example.com"),
            ),
        )
        // Safe core CDN hosts (YouTube, Google Fonts) are preserved
        assertFalse(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://r3---sn-4g5e6nze.googlevideo.com/videoplayback",
                pageHost = "m.youtube.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
        // Same-host first-party assets are preserved
        assertFalse(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://example.com/main.js",
                pageHost = "example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
            ),
        )
    }

    @Test
    fun `cosmetic script includes lazy image loader only in 4gb extreme mode`() {
        val extremeScript = AdShieldEngine.buildCosmeticAndSkipperScript(
            adShieldActive = true,
            cookieWallSkip = true,
            darkMode = false,
            isYouTube = false,
            isExtreme4GbMode = true,
        )
        val balancedScript = AdShieldEngine.buildCosmeticAndSkipperScript(
            adShieldActive = true,
            cookieWallSkip = true,
            darkMode = false,
            isYouTube = false,
            isExtreme4GbMode = false,
        )
        assertTrue(extremeScript.contains("img.loading = 'lazy'"))
        assertFalse(balancedScript.contains("img.loading = 'lazy'"))
    }

    @Test
    fun `url utils resolves internal urls domains and search queries`() {
        assertEquals(
            ArchyInternalUrls.SETTINGS,
            UrlUtils.resolveInput("archy://settings", SearchEngine.GOOGLE),
        )
        assertEquals(
            ArchyInternalUrls.DOWNLOADS,
            UrlUtils.resolveInput("archy://downloads", SearchEngine.GOOGLE),
        )
        assertEquals(
            "https://adblock.turtlecute.org",
            UrlUtils.resolveInput("adblock.turtlecute.org", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            "https://search.brave.com/search?q=catppuccin+mocha",
            UrlUtils.resolveInput("catppuccin mocha", SearchEngine.BRAVE),
        )
    }

    @Test
    fun `extreme 4gb mode enforces ram cap and configurable bare minimum per tab`() {
        val extreme1024 = BrowserSettings(
            memoryProfile = MemoryProfile.EXTREME_4GB,
            extremeRamCapMb = 1024,
            bareMinTabMb = 300,
        )
        val telemetryLowPss = RamTelemetry(appPssMb = 180, effectiveCapMb = 1024)

        // 1 -> 2 tabs: 1024 / 2 = 512 >= 300, 180 + 300 = 480 <= 1024
        assertTrue(RamMonitor.canOpenNewTab(1, extreme1024, telemetryLowPss))
        // 2 -> 3 tabs: 1024 / 3 = 341 >= 300
        assertTrue(RamMonitor.canOpenNewTab(2, extreme1024, telemetryLowPss))
        // 3 -> 4 tabs: 1024 / 4 = 256 < 300 -> must block!
        assertFalse(RamMonitor.canOpenNewTab(3, extreme1024, telemetryLowPss))

        // Lowering bare minimum to 200 MB unlocks 4th and 5th tabs (1024 / 4 = 256 >= 200)
        val extreme200Floor = extreme1024.copy(bareMinTabMb = 200)
        assertTrue(RamMonitor.canOpenNewTab(3, extreme200Floor, telemetryLowPss))

        // High PSS exceeding cap on next tab (1350 + 300 > 1600)
        val extreme1600 = BrowserSettings(
            memoryProfile = MemoryProfile.EXTREME_4GB,
            extremeRamCapMb = 1600,
            bareMinTabMb = 300,
        )
        val telemetryHighPss = RamTelemetry(appPssMb = 1350, effectiveCapMb = 1600)
        assertFalse(RamMonitor.canOpenNewTab(1, extreme1600, telemetryHighPss))

        // Balanced mode allows opening tabs
        val balanced = extreme1600.copy(memoryProfile = MemoryProfile.BALANCED_8GB)
        assertTrue(RamMonitor.canOpenNewTab(6, balanced, telemetryHighPss))
    }

    @Test
    fun `preferences repository persists settings bookmarks history downloads whitelist and blocked count`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BrowserPreferencesRepository(context)

        val settings = BrowserSettings(
            searchEngine = SearchEngine.BRAVE,
            memoryProfile = MemoryProfile.EXTREME_4GB,
            extremeRamCapMb = 1536,
            bareMinTabMb = 250,
            adShieldEnabled = true,
            cookieWallSkipEnabled = false,
            universalDarkMode = true,
            desktopMode = true,
            pageZoomPercent = 125,
            blockThirdPartyCookies = false,
            blockAutoplay = false,
            javaScriptEnabled = false,
            userAgentMode = UserAgentMode.FIREFOX,
        )
        repo.saveSettings(settings)
        repo.saveTotalAdsBlocked(42L)
        repo.saveWhitelist(setOf("example.com"))
        repo.saveBookmarks(listOf(BookmarkEntry("https://example.com", "Example", 100L)))
        repo.saveHistory(listOf(HistoryEntry("https://kotlinlang.org", "Kotlin", 200L)))
        repo.saveDownloads(
            listOf(
                DownloadEntry(
                    id = "dl-1",
                    fileName = "archy.apk",
                    url = "https://example.com/archy.apk",
                    mimeType = "application/vnd.android.package-archive",
                    startedAtMillis = 300L,
                ),
            ),
        )
        repo.saveDisabledExtensions(setOf("sample_addon"))

        assertEquals(settings, repo.loadSettings())
        assertEquals(42L, repo.loadTotalAdsBlocked())
        assertEquals(setOf("example.com"), repo.loadWhitelist())
        assertEquals(1, repo.loadBookmarks().size)
        assertEquals("Kotlin", repo.loadHistory().first().title)
        assertEquals("archy.apk", repo.loadDownloads().first().fileName)
        assertEquals(setOf("sample_addon"), repo.loadDisabledExtensions())
    }

    @Test
    fun `extension engine unpacks xpi parses filters respects safe core hosts and toggles enabled state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ExtensionEngine(context)
        engine.extensionsDir.deleteRecursively()
        engine.extensionsDir.mkdirs()

        // Create a synthetic .xpi archive inside extensionsDir
        val xpiFile = File(engine.extensionsDir, "test_shield.xpi")
        ZipOutputStream(FileOutputStream(xpiFile)).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
            addEntry(
                "manifest.json",
                """
                {
                  "manifest_version": 2,
                  "name": "__MSG_extName__",
                  "version": "2.4.1",
                  "description": "Blocks extra trackers and darkens boxes",
                  "browser_action": { "default_popup": "popup.html" },
                  "options_ui": { "page": "options.html" },
                  "content_scripts": [{
                    "js": ["content.js"],
                    "css": ["style.css"]
                  }]
                }
                """.trimIndent(),
            )
            addEntry(
                "_locales/en/messages.json",
                """{"extName":{"message":"Test Shield Addon"}}""",
            )
            addEntry("popup.html", "<html><head><title>Popup</title></head><body>Hi</body></html>")
            addEntry("options.html", "<html><body>Options</body></html>")
            addEntry("content.js", "window.__testExtLoaded = true;")
            addEntry("style.css", ".annoying-banner { display: none; }")
            addEntry(
                "filters.txt",
                """
                ! Comment
                ||tracker.badsite.org^
                ||googlevideo.com^
                0.0.0.0 telemetry.evil.net
                """.trimIndent(),
            )
        }

        val enabledCache = engine.rebuildCache(disabledExtensions = emptySet())
        assertEquals(1, enabledCache.installedExtensions.size)
        val ext = enabledCache.installedExtensions.first()
        assertEquals("test_shield", ext.id)
        assertEquals("Test Shield Addon", ext.displayName)
        assertEquals("2.4.1", ext.version)
        assertEquals("popup.html", ext.popupRelPath)
        assertEquals("options.html", ext.optionsRelPath)
        assertTrue(ext.enabled)

        // Extra filter domains parsed & googlevideo.com excluded by safeCoreHosts
        assertTrue(enabledCache.extraFilterDomains.contains("tracker.badsite.org"))
        assertTrue(enabledCache.extraFilterDomains.contains("telemetry.evil.net"))
        assertFalse(enabledCache.extraFilterDomains.contains("googlevideo.com"))

        // Scoped WebExtension JS & CSS generated
        assertTrue(enabledCache.customJs.contains("__archyCreateExtAPI(\"test_shield\")"))
        assertTrue(enabledCache.customJs.contains("window.__testExtLoaded = true;"))
        assertTrue(enabledCache.customCss.contains(".annoying-banner"))

        // AdShieldEngine honors extraBlockedDomains and preserves 127.0.0.1
        assertTrue(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "https://pixel.tracker.badsite.org/hit",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
                extraBlockedDomains = enabledCache.extraFilterDomains,
            ),
        )
        assertFalse(
            AdShieldEngine.shouldBlockRequest(
                requestUrl = "http://127.0.0.1:8080/ext/test_shield/popup.html",
                pageHost = "news.example.com",
                adShieldEnabled = true,
                whitelist = emptySet(),
                extraBlockedDomains = enabledCache.extraFilterDomains,
            ),
        )

        // Disabling extension stops JS/CSS/filters while keeping entry listed
        val disabledCache = engine.rebuildCache(disabledExtensions = setOf("test_shield"))
        assertEquals(1, disabledCache.installedExtensions.size)
        assertFalse(disabledCache.installedExtensions.first().enabled)
        assertTrue(disabledCache.extraFilterDomains.isEmpty())
        assertTrue(disabledCache.customJs.isBlank())

        // Local HTTP server serves popup HTML with injected polyfill & persists storage
        val server = ExtensionLocalServer(engine.extensionsDir, engine.storageDir) {
            ExtensionEngine.WEBEXT_POLYFILL_JS
        }
        val port = server.start()
        try {
            assertTrue(port > 0)
            val popupBody = URL("http://127.0.0.1:$port/ext/test_shield/popup.html")
                .openConnection()
                .getInputStream()
                .bufferedReader()
                .use { it.readText() }
            assertTrue(popupBody.contains("window.__archyPolyfillInstalled"))
            assertTrue(popupBody.contains("window.__archyCurrentExtId=\"test_shield\""))

            val postConn = (URL("http://127.0.0.1:$port/__archy_api/storage?ext=test_shield&area=local")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            postConn.outputStream.use { it.write("""{"theme":"mocha"}""".toByteArray()) }
            assertEquals(200, postConn.responseCode)
            postConn.disconnect()

            val storedJson = URL("http://127.0.0.1:$port/__archy_api/storage?ext=test_shield&area=local")
                .openConnection()
                .getInputStream()
                .bufferedReader()
                .use { it.readText() }
            assertTrue(storedJson.contains("\"theme\":\"mocha\""))
        } finally {
            server.stop()
            engine.removeExtension("test_shield")
        }
        assertTrue(engine.rebuildCache(emptySet()).installedExtensions.isEmpty())
    }

    @Test
    fun `internal extension and store urls normalize properly`() {
        assertEquals(
            ArchyInternalUrls.EXTENSIONS,
            UrlUtils.resolveInput("archy://extensions", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            ArchyInternalUrls.STORE,
            UrlUtils.resolveInput("archy://store", SearchEngine.DUCKDUCKGO),
        )
    }
}
