package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ArchyInternalUrls
import com.example.model.BookmarkEntry
import com.example.model.BrowserSettings
import com.example.model.DownloadEntry
import com.example.model.HistoryEntry
import com.example.model.MemoryProfile
import com.example.model.SearchEngine
import com.example.model.UserAgentMode
import org.json.JSONArray
import org.json.JSONObject

class BrowserPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )
    private val appContext: Context = context.applicationContext

    fun loadSettings(): BrowserSettings {
        val engineName = prefs.getString(KEY_SEARCH_ENGINE, SearchEngine.DUCKDUCKGO.name)
        val searchEngine = runCatching { SearchEngine.valueOf(engineName ?: "") }
            .getOrDefault(SearchEngine.DUCKDUCKGO)

        val defaultProfile = RamMonitor.recommendProfile(appContext)
        val profileName = prefs.getString(KEY_MEMORY_PROFILE, defaultProfile.name)
        val memoryProfile = runCatching { MemoryProfile.valueOf(profileName ?: "") }
            .getOrDefault(defaultProfile)

        val uaName = prefs.getString(KEY_USER_AGENT_MODE, UserAgentMode.DEFAULT.name)
        val userAgentMode = runCatching { UserAgentMode.valueOf(uaName ?: "") }
            .getOrDefault(UserAgentMode.DEFAULT)

        return BrowserSettings(
            searchEngine = searchEngine,
            memoryProfile = memoryProfile,
            extremeRamCapMb = prefs.getInt(KEY_EXTREME_RAM_CAP_MB, 1600),
            bareMinTabMb = prefs.getInt(KEY_BARE_MIN_TAB_MB, 300),
            adShieldEnabled = prefs.getBoolean(KEY_AD_SHIELD_ENABLED, true),
            cookieWallSkipEnabled = prefs.getBoolean(KEY_COOKIE_WALL_SKIP, true),
            universalDarkMode = prefs.getBoolean(KEY_UNIVERSAL_DARK_MODE, false),
            desktopMode = prefs.getBoolean(KEY_DESKTOP_MODE, false),
            pageZoomPercent = prefs.getInt(KEY_PAGE_ZOOM_PERCENT, 100),
            blockThirdPartyCookies = prefs.getBoolean(KEY_BLOCK_THIRD_PARTY_COOKIES, true),
            blockAutoplay = prefs.getBoolean(KEY_BLOCK_AUTOPLAY, true),
            javaScriptEnabled = prefs.getBoolean(KEY_JAVASCRIPT_ENABLED, true),
            userAgentMode = userAgentMode,
        )
    }

    fun saveSettings(settings: BrowserSettings) {
        prefs.edit()
            .putString(KEY_SEARCH_ENGINE, settings.searchEngine.name)
            .putString(KEY_MEMORY_PROFILE, settings.memoryProfile.name)
            .putInt(KEY_EXTREME_RAM_CAP_MB, settings.extremeRamCapMb)
            .putInt(KEY_BARE_MIN_TAB_MB, settings.bareMinTabMb)
            .putBoolean(KEY_AD_SHIELD_ENABLED, settings.adShieldEnabled)
            .putBoolean(KEY_COOKIE_WALL_SKIP, settings.cookieWallSkipEnabled)
            .putBoolean(KEY_UNIVERSAL_DARK_MODE, settings.universalDarkMode)
            .putBoolean(KEY_DESKTOP_MODE, settings.desktopMode)
            .putInt(KEY_PAGE_ZOOM_PERCENT, settings.pageZoomPercent)
            .putBoolean(KEY_BLOCK_THIRD_PARTY_COOKIES, settings.blockThirdPartyCookies)
            .putBoolean(KEY_BLOCK_AUTOPLAY, settings.blockAutoplay)
            .putBoolean(KEY_JAVASCRIPT_ENABLED, settings.javaScriptEnabled)
            .putString(KEY_USER_AGENT_MODE, settings.userAgentMode.name)
            .apply()
    }

    fun loadTotalAdsBlocked(): Long {
        return prefs.getLong(KEY_TOTAL_ADS_BLOCKED, 0L)
    }

    fun saveTotalAdsBlocked(total: Long) {
        prefs.edit().putLong(KEY_TOTAL_ADS_BLOCKED, total).apply()
    }

    fun loadWhitelist(): Set<String> {
        val raw = prefs.getStringSet(KEY_WHITELIST_SITES, emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun saveWhitelist(sites: Set<String>) {
        prefs.edit().putStringSet(KEY_WHITELIST_SITES, HashSet(sites)).apply()
    }

    fun loadDisabledExtensions(): Set<String> {
        val raw = prefs.getStringSet(KEY_DISABLED_EXTENSIONS, emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun saveDisabledExtensions(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_DISABLED_EXTENSIONS, HashSet(ids)).apply()
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY_JSON, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url", "")
                    if (url.isNotBlank() && !ArchyInternalUrls.isInternal(url)) {
                        add(
                            HistoryEntry(
                                url = url,
                                title = obj.optString("title", url),
                                visitedAtMillis = obj.optLong("visitedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(entries: List<HistoryEntry>) {
        val array = JSONArray()
        entries.take(MAX_HISTORY_ITEMS).forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("url", entry.url)
                    put("title", entry.title)
                    put("visitedAtMillis", entry.visitedAtMillis)
                },
            )
        }
        prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply()
    }

    fun loadBookmarks(): List<BookmarkEntry> {
        val raw = prefs.getString(KEY_BOOKMARKS_JSON, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url", "")
                    if (url.isNotBlank()) {
                        add(
                            BookmarkEntry(
                                url = url,
                                title = obj.optString("title", url),
                                addedAtMillis = obj.optLong("addedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(entries: List<BookmarkEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("url", entry.url)
                    put("title", entry.title)
                    put("addedAtMillis", entry.addedAtMillis)
                },
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS_JSON, array.toString()).apply()
    }

    fun loadDownloads(): List<DownloadEntry> {
        val raw = prefs.getString(KEY_DOWNLOADS_JSON, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val fileName = obj.optString("fileName", "")
                    val url = obj.optString("url", "")
                    if (fileName.isNotBlank() && url.isNotBlank()) {
                        add(
                            DownloadEntry(
                                id = obj.optString("id", fileName + i),
                                fileName = fileName,
                                url = url,
                                mimeType = obj.optString("mimeType", "application/octet-stream"),
                                startedAtMillis = obj.optLong("startedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloads(entries: List<DownloadEntry>) {
        val array = JSONArray()
        entries.take(MAX_DOWNLOAD_ITEMS).forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("fileName", entry.fileName)
                    put("url", entry.url)
                    put("mimeType", entry.mimeType)
                    put("startedAtMillis", entry.startedAtMillis)
                },
            )
        }
        prefs.edit().putString(KEY_DOWNLOADS_JSON, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "archy_browser_prefs"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_MEMORY_PROFILE = "memory_profile"
        private const val KEY_EXTREME_RAM_CAP_MB = "extreme_ram_cap_mb"
        private const val KEY_BARE_MIN_TAB_MB = "bare_min_tab_mb"
        private const val KEY_AD_SHIELD_ENABLED = "ad_shield_enabled"
        private const val KEY_COOKIE_WALL_SKIP = "cookie_wall_skip_enabled"
        private const val KEY_UNIVERSAL_DARK_MODE = "universal_dark_mode"
        private const val KEY_DESKTOP_MODE = "desktop_mode"
        private const val KEY_PAGE_ZOOM_PERCENT = "page_zoom_percent"
        private const val KEY_BLOCK_THIRD_PARTY_COOKIES = "block_third_party_cookies"
        private const val KEY_BLOCK_AUTOPLAY = "block_autoplay"
        private const val KEY_JAVASCRIPT_ENABLED = "javascript_enabled"
        private const val KEY_USER_AGENT_MODE = "user_agent_mode"
        private const val KEY_TOTAL_ADS_BLOCKED = "total_ads_blocked"
        private const val KEY_WHITELIST_SITES = "whitelist_sites"
        private const val KEY_DISABLED_EXTENSIONS = "disabled_extensions"
        private const val KEY_HISTORY_JSON = "history_json"
        private const val KEY_BOOKMARKS_JSON = "bookmarks_json"
        private const val KEY_DOWNLOADS_JSON = "downloads_json"
        private const val MAX_HISTORY_ITEMS = 250
        private const val MAX_DOWNLOAD_ITEMS = 100
    }
}
