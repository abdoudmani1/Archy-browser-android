package com.example.model

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

object ArchyInternalUrls {
    const val SCHEME = "archy://"
    const val START = "archy://start"
    const val SETTINGS = "archy://settings"
    const val HISTORY = "archy://history"
    const val BOOKMARKS = "archy://bookmarks"
    const val DOWNLOADS = "archy://downloads"
    const val EXTENSIONS = "archy://extensions"
    const val STORE = "archy://store"

    fun isInternal(url: String): Boolean {
        return url.trim().lowercase().startsWith(SCHEME)
    }

    fun normalize(url: String): String {
        val trimmed = url.trim().lowercase().trimEnd('/')
        return when (trimmed) {
            "archy://start", "archy://home", "archy:" -> START
            "archy://settings", "archy://config" -> SETTINGS
            "archy://history" -> HISTORY
            "archy://bookmarks", "archy://saved" -> BOOKMARKS
            "archy://downloads" -> DOWNLOADS
            "archy://extensions", "archy://addons" -> EXTENSIONS
            "archy://store" -> STORE
            else -> START
        }
    }

    fun displayTitle(url: String): String {
        return when (normalize(url)) {
            START -> "Start Page"
            SETTINGS -> "Settings"
            HISTORY -> "History"
            BOOKMARKS -> "Bookmarks"
            DOWNLOADS -> "Downloads"
            EXTENSIONS -> "Extensions"
            STORE -> "Add-on Store"
            else -> "Archy Browser"
        }
    }
}

enum class SearchEngine(
    val displayName: String,
    val baseUrl: String,
) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("Brave", "https://search.brave.com/search?q="),
    ;

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return "$baseUrl$encoded"
    }
}

enum class UserAgentMode(
    val displayName: String,
    val userAgent: String?,
) {
    DEFAULT("Default", null),
    CHROME_DESKTOP(
        "Chrome",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    ),
    FIREFOX(
        "Firefox",
        "Mozilla/5.0 (X11; Linux x86_64; rv:128.0) Gecko/20100101 Firefox/128.0",
    ),
}

enum class MemoryProfile(
    val displayName: String,
    val subtitle: String,
    val defaultCapMb: Int,
) {
    EXTREME_4GB(
        displayName = "4GB Extreme",
        subtitle = "Strict RAM cap & 300 MB/tab floor",
        defaultCapMb = 1600,
    ),
    BALANCED_8GB(
        displayName = "8GB Balanced",
        subtitle = "Smart background cache & multi-tab headroom",
        defaultCapMb = 3200,
    ),
    PERFORMANCE_16GB(
        displayName = "16GB+ Performance",
        subtitle = "Unrestricted WebView caching & high concurrency",
        defaultCapMb = 6400,
    ),
}

data class RamCapPreset(
    val label: String,
    val capMb: Int,
)

val ExtremeRamCapPresets = listOf(
    RamCapPreset("1.0 GB", 1024),
    RamCapPreset("1.5 GB", 1536),
    RamCapPreset("1.6 GB", 1600),
    RamCapPreset("2.0 GB", 2048),
    RamCapPreset("3.0 GB", 3072),
)

val ExtremeBareMinPresets = listOf(200, 250, 300, 400)

val PageZoomPresets = listOf(90, 100, 110, 125, 150)

const val EXTREME_MIN_RAM_PER_TAB_MB = 300

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val memoryProfile: MemoryProfile = MemoryProfile.EXTREME_4GB,
    val extremeRamCapMb: Int = 1600,
    val bareMinTabMb: Int = EXTREME_MIN_RAM_PER_TAB_MB,
    val adShieldEnabled: Boolean = true,
    val cookieWallSkipEnabled: Boolean = true,
    val universalDarkMode: Boolean = false,
    val desktopMode: Boolean = false,
    val pageZoomPercent: Int = 100,
    val blockThirdPartyCookies: Boolean = true,
    val blockAutoplay: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val userAgentMode: UserAgentMode = UserAgentMode.DEFAULT,
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = ArchyInternalUrls.START,
    val title: String = "Start Page",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val adsBlockedOnPage: Int = 0,
    val isSuspended: Boolean = false,
) {
    val isInternal: Boolean
        get() = ArchyInternalUrls.isInternal(url)
}

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAtMillis: Long,
)

data class BookmarkEntry(
    val url: String,
    val title: String,
    val addedAtMillis: Long,
)

data class DownloadEntry(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val url: String,
    val mimeType: String,
    val startedAtMillis: Long,
)

data class RamTelemetry(
    val appPssMb: Int = 0,
    val systemUsedMb: Int = 0,
    val systemAvailMb: Int = 0,
    val systemTotalMb: Int = 0,
    val perTabBudgetMb: Int = 0,
    val effectiveCapMb: Int = 1600,
    val tabCount: Int = 1,
)

data class InstalledExtension(
    val id: String,
    val displayName: String,
    val description: String,
    val version: String,
    val kind: String,
    val enabled: Boolean,
    val iconDataUri: String,
    val popupRelPath: String? = null,
    val optionsRelPath: String? = null,
)

data class StoreAddonItem(
    val slug: String,
    val name: String,
    val summary: String,
    val author: String,
    val iconUrl: String,
    val xpiUrl: String,
    val averageDailyUsers: Long,
)

