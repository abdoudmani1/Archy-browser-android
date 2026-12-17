package com.example.ui

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdShieldEngine
import com.example.data.BrowserPreferencesRepository
import com.example.data.ExtensionCache
import com.example.data.ExtensionEngine
import com.example.data.ExtensionLocalServer
import com.example.data.RamMonitor
import com.example.data.UrlUtils
import com.example.model.ArchyInternalUrls
import com.example.model.BookmarkEntry
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.DownloadEntry
import com.example.model.HistoryEntry
import com.example.model.InstalledExtension
import com.example.model.MemoryProfile
import com.example.model.RamTelemetry
import com.example.model.SearchEngine
import com.example.model.StoreAddonItem
import com.example.model.UserAgentMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = tabs.first().id,
    val settings: BrowserSettings = BrowserSettings(),
    val history: List<HistoryEntry> = emptyList(),
    val bookmarks: List<BookmarkEntry> = emptyList(),
    val downloads: List<DownloadEntry> = emptyList(),
    val whitelist: Set<String> = emptySet(),
    val totalAdsBlocked: Long = 0L,
    val ramTelemetry: RamTelemetry = RamTelemetry(),
    val canOpenNewTab: Boolean = true,
    val isAdShieldDialogOpen: Boolean = false,
    val isExtensionsMenuOpen: Boolean = false,
    val isTabSwitcherOpen: Boolean = false,
    val closedTabs: List<String> = emptyList(),
    val isFindBarOpen: Boolean = false,
    val findQuery: String = "",
    val installedExtensions: List<InstalledExtension> = emptyList(),
    val extServerPort: Int = 0,
    val installingAddons: Set<String> = emptySet(),
    val storeQuery: String = "",
    val storeItems: List<StoreAddonItem> = emptyList(),
    val isStoreLoading: Boolean = false,
    val storeStatusMessage: String? = null,
    val storeError: String? = null,
    val snackbarMessage: String? = null,
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BrowserPreferencesRepository(application)
    private val extensionEngine = ExtensionEngine(application)
    private val extensionServer = ExtensionLocalServer(
        extensionsDir = extensionEngine.extensionsDir,
        storageDir = extensionEngine.storageDir,
        polyfillProvider = { ExtensionEngine.WEBEXT_POLYFILL_JS },
    )

    private val settingsRef = AtomicReference(repository.loadSettings())
    private val whitelistRef = AtomicReference(repository.loadWhitelist())
    private val disabledExtensionsRef = AtomicReference(repository.loadDisabledExtensions())
    private val extensionCacheRef = AtomicReference(ExtensionCache())
    private val tabHostMap = ConcurrentHashMap<String, String>()
    private val webViews = ConcurrentHashMap<String, WebView>()
    private val returnUrlBeforeInternal = ConcurrentHashMap<String, String>()

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    init {
        val port = extensionServer.start()
        val initialCache = extensionEngine.rebuildCache(disabledExtensionsRef.get())
        extensionCacheRef.set(initialCache)
        _uiState.update {
            it.copy(
                extServerPort = port,
                installedExtensions = initialCache.installedExtensions,
            )
        }
        startTelemetryPolling()
    }

    private fun createInitialState(): BrowserUiState {
        val initialTab = BrowserTab()
        val settings = settingsRef.get()
        val telemetry = RamMonitor.readTelemetry(getApplication(), settings, 1)
        return BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            settings = settings,
            history = repository.loadHistory(),
            bookmarks = repository.loadBookmarks(),
            downloads = repository.loadDownloads(),
            whitelist = whitelistRef.get(),
            totalAdsBlocked = repository.loadTotalAdsBlocked(),
            ramTelemetry = telemetry,
            canOpenNewTab = RamMonitor.canOpenNewTab(1, settings, telemetry),
        )
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                refreshTelemetry()
                delay(1500L)
            }
        }
    }

    fun refreshTelemetry() {
        val state = _uiState.value
        val telemetry = RamMonitor.readTelemetry(
            context = getApplication(),
            settings = state.settings,
            tabCount = state.tabs.size,
        )
        val canOpen = RamMonitor.canOpenNewTab(
            currentTabCount = state.tabs.size,
            settings = state.settings,
            telemetry = telemetry,
        )
        _uiState.update {
            it.copy(
                ramTelemetry = telemetry,
                canOpenNewTab = canOpen,
            )
        }
        val capMb = state.settings.extremeRamCapMb.coerceAtLeast(512)
        if (state.settings.memoryProfile == MemoryProfile.EXTREME_4GB &&
            state.tabs.size > 1 &&
            telemetry.appPssMb >= (capMb * 85) / 100
        ) {
            suspendBackgroundTabs(state.activeTabId)
        }
    }

    fun registerWebView(tabId: String, webView: WebView) {
        webViews[tabId] = webView
    }

    fun getWebView(tabId: String): WebView? = webViews[tabId]

    fun getSettingsSnapshot(): BrowserSettings = settingsRef.get()

    fun getWhitelistSnapshot(): Set<String> = whitelistRef.get()

    fun isAdBlockingActiveSnapshot(): Boolean {
        return settingsRef.get().adShieldEnabled || extensionCacheRef.get().anyEnabledAdblockExt
    }

    fun getExtraBlockedDomainsSnapshot(): Set<String> = extensionCacheRef.get().extraFilterDomains

    fun getExtensionCacheSnapshot(): ExtensionCache = extensionCacheRef.get()

    fun getExtServerPort(): Int = extensionServer.port

    fun getPageHost(tabId: String): String? = tabHostMap[tabId]

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun navigateActiveTab(rawInput: String) {
        val state = _uiState.value
        val resolved = UrlUtils.resolveInput(rawInput, state.settings.searchEngine)
        navigateTab(state.activeTabId, resolved)
    }

    fun navigateTab(tabId: String, url: String) {
        if (tabId == _uiState.value.activeTabId && _uiState.value.isFindBarOpen) {
            closeFindBar()
        }
        val normalized = if (ArchyInternalUrls.isInternal(url)) {
            ArchyInternalUrls.normalize(url)
        } else {
            url
        }

        val currentTab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        if (currentTab != null &&
            ArchyInternalUrls.isInternal(normalized) &&
            normalized != ArchyInternalUrls.START &&
            !currentTab.isInternal
        ) {
            returnUrlBeforeInternal[tabId] = currentTab.url
        } else if (!ArchyInternalUrls.isInternal(normalized) || normalized == ArchyInternalUrls.START) {
            returnUrlBeforeInternal.remove(tabId)
        }

        if (ArchyInternalUrls.isInternal(normalized)) {
            tabHostMap.remove(tabId)
            webViews[tabId]?.stopLoading()
            updateTab(tabId) { tab ->
                tab.copy(
                    url = normalized,
                    title = ArchyInternalUrls.displayTitle(normalized),
                    isLoading = false,
                    progress = 0,
                    adsBlockedOnPage = 0,
                    canGoBack = false,
                    canGoForward = false,
                    isSuspended = false,
                )
            }
            if (normalized == ArchyInternalUrls.STORE &&
                _uiState.value.storeItems.isEmpty() &&
                !_uiState.value.isStoreLoading
            ) {
                searchStoreAddons(null)
            }
        } else {
            val host = UrlUtils.extractHost(normalized)
            if (host != null) {
                tabHostMap[tabId] = host
            } else {
                tabHostMap.remove(tabId)
            }
            updateTab(tabId) { tab ->
                tab.copy(
                    url = normalized,
                    title = host ?: normalized,
                    isLoading = true,
                    progress = 10,
                    adsBlockedOnPage = 0,
                    isSuspended = false,
                )
            }
            val wv = webViews[tabId]
            if (wv != null && wv.url != normalized) {
                wv.onResume()
                wv.loadUrl(normalized)
            }
        }
    }

    fun onPageStarted(tabId: String, url: String) {
        if (ArchyInternalUrls.isInternal(url) || url == "about:blank") return
        val host = UrlUtils.extractHost(url)
        if (host != null) {
            tabHostMap[tabId] = host
        }
        val previousUrl = _uiState.value.tabs.firstOrNull { it.id == tabId }?.url
        val isNewNavigation = previousUrl != url
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                isLoading = true,
                progress = 15,
                isSuspended = false,
                adsBlockedOnPage = if (isNewNavigation) 0 else tab.adsBlockedOnPage,
            )
        }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) { tab ->
            if (tab.isInternal || tab.isSuspended) tab
            else tab.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress in 1..99,
            )
        }
    }

    fun onTitleReceived(tabId: String, title: String) {
        if (title.isBlank() || title == "about:blank") return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isInternal || tab.isSuspended) return
        updateTab(tabId) { it.copy(title = title) }
        recordHistory(url = tab.url, title = title)
    }

    fun onPageFinished(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) {
        if (ArchyInternalUrls.isInternal(url) || url == "about:blank") return
        val host = UrlUtils.extractHost(url)
        if (host != null) {
            tabHostMap[tabId] = host
        }
        val currentTitle = webViews[tabId]?.title?.takeIf { it.isNotBlank() }
            ?: host
            ?: url
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                title = currentTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        recordHistory(url = url, title = currentTitle)
    }

    fun onAdBlocked(tabId: String, count: Int = 1) {
        val safeCount = count.coerceIn(1, 50)
        viewModelScope.launch {
            var newTotal = 0L
            _uiState.update { state ->
                newTotal = state.totalAdsBlocked + safeCount
                val updatedTabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(adsBlockedOnPage = tab.adsBlockedOnPage + safeCount)
                    } else {
                        tab
                    }
                }
                state.copy(
                    tabs = updatedTabs,
                    totalAdsBlocked = newTotal,
                )
            }
            repository.saveTotalAdsBlocked(newTotal)
        }
    }

    fun triggerElementPicker() {
        val activeTab = _uiState.value.activeTab
        setAdShieldDialogOpen(false)
        if (activeTab.isInternal) {
            _uiState.update { it.copy(snackbarMessage = "Open a webpage first to pick elements") }
            return
        }
        webViews[activeTab.id]?.evaluateJavascript(AdShieldEngine.buildElementPickerScript(), null)
    }

    fun reloadOrStopActiveTab() {
        val tab = _uiState.value.activeTab
        if (tab.isInternal) return
        val wv = webViews[tab.id] ?: return
        if (tab.isLoading) {
            wv.stopLoading()
            updateTab(tab.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            updateTab(tab.id) { it.copy(adsBlockedOnPage = 0, isLoading = true, progress = 10) }
            wv.reload()
        }
    }

    fun canHandleBackNavigation(): Boolean {
        val state = _uiState.value
        if (state.isAdShieldDialogOpen ||
            state.isExtensionsMenuOpen ||
            state.isTabSwitcherOpen ||
            state.isFindBarOpen
        ) {
            return true
        }
        val activeTab = state.activeTab
        if (!activeTab.isInternal) return true
        return ArchyInternalUrls.normalize(activeTab.url) != ArchyInternalUrls.START
    }

    fun handleBackNavigation(): Boolean {
        val state = _uiState.value
        if (state.isAdShieldDialogOpen) {
            setAdShieldDialogOpen(false)
            return true
        }
        if (state.isExtensionsMenuOpen) {
            setExtensionsMenuOpen(false)
            return true
        }
        if (state.isTabSwitcherOpen) {
            setTabSwitcherOpen(false)
            return true
        }
        if (state.isFindBarOpen) {
            closeFindBar()
            return true
        }

        val activeTab = state.activeTab
        if (!activeTab.isInternal) {
            val wv = webViews[activeTab.id]
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
                return true
            }
            navigateToStart(activeTab.id)
            return true
        }

        val currentInternal = ArchyInternalUrls.normalize(activeTab.url)
        if (currentInternal != ArchyInternalUrls.START) {
            val prev = returnUrlBeforeInternal.remove(activeTab.id)
            if (!prev.isNullOrBlank()) {
                navigateTab(activeTab.id, prev)
            } else {
                navigateToStart(activeTab.id)
            }
            return true
        }

        return false
    }

    private fun navigateToStart(tabId: String) {
        tabHostMap.remove(tabId)
        returnUrlBeforeInternal.remove(tabId)
        webViews[tabId]?.apply {
            stopLoading()
            loadUrl("about:blank")
            clearHistory()
        }
        updateTab(tabId) {
            it.copy(
                url = ArchyInternalUrls.START,
                title = ArchyInternalUrls.displayTitle(ArchyInternalUrls.START),
                isLoading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                adsBlockedOnPage = 0,
            )
        }
    }

    fun openNewTab(initialUrl: String = ArchyInternalUrls.START) {
        val state = _uiState.value
        if (!state.canOpenNewTab) {
            _uiState.update {
                it.copy(snackbarMessage = "4GB Extreme limit reached — remove a tab for less RAM")
            }
            return
        }
        val newTab = BrowserTab(
            url = initialUrl,
            title = if (ArchyInternalUrls.isInternal(initialUrl)) {
                ArchyInternalUrls.displayTitle(initialUrl)
            } else {
                UrlUtils.extractHost(initialUrl) ?: initialUrl
            },
        )
        _uiState.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = newTab.id,
                isTabSwitcherOpen = false,
            )
        }
        refreshTelemetry()
        syncWebViewLifecycleStates(newTab.id)
    }

    fun openNewTabFromWindow(url: String) {
        if (_uiState.value.canOpenNewTab) {
            openNewTab(url)
        } else {
            navigateActiveTab(url)
            _uiState.update {
                it.copy(snackbarMessage = "4GB Extreme RAM limit reached — opened link in current tab")
            }
        }
    }

    fun selectTab(tabId: String) {
        closeFindBar()
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                isTabSwitcherOpen = false,
            )
        }
        restoreTabIfSuspended(tabId)
        syncWebViewLifecycleStates(tabId)
    }

    fun closeTab(tabId: String) {
        val currentTabs = _uiState.value.tabs
        val closingTab = currentTabs.firstOrNull { it.id == tabId }
        val pushedClosed = if (closingTab != null && !closingTab.isInternal && closingTab.url.isNotBlank()) {
            (listOf(closingTab.url) + _uiState.value.closedTabs).take(15)
        } else {
            _uiState.value.closedTabs
        }

        if (currentTabs.size <= 1) {
            navigateToStart(tabId)
            _uiState.update {
                it.copy(
                    isTabSwitcherOpen = false,
                    closedTabs = pushedClosed,
                )
            }
            refreshTelemetry()
            return
        }

        val index = currentTabs.indexOfFirst { it.id == tabId }
        val remaining = currentTabs.filterNot { it.id == tabId }
        val nextActiveId = if (_uiState.value.activeTabId == tabId) {
            remaining.getOrElse((index - 1).coerceAtLeast(0)) { remaining.first() }.id
        } else {
            _uiState.value.activeTabId
        }

        destroyWebView(tabId)
        tabHostMap.remove(tabId)
        returnUrlBeforeInternal.remove(tabId)

        _uiState.update {
            it.copy(
                tabs = remaining,
                activeTabId = nextActiveId,
                closedTabs = pushedClosed,
            )
        }
        restoreTabIfSuspended(nextActiveId)
        refreshTelemetry()
        syncWebViewLifecycleStates(nextActiveId)
    }

    fun reopenClosedTab() {
        val closed = _uiState.value.closedTabs
        if (closed.isEmpty()) return
        if (!_uiState.value.canOpenNewTab) {
            _uiState.update {
                it.copy(snackbarMessage = "4GB Extreme limit reached — remove a tab before reopening")
            }
            return
        }
        val url = closed.first()
        _uiState.update { it.copy(closedTabs = closed.drop(1)) }
        openNewTab(url)
    }

    private fun destroyWebView(tabId: String) {
        webViews.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.clearHistory()
            wv.removeAllViews()
            wv.destroy()
        }
    }

    private fun suspendBackgroundTabs(activeId: String) {
        var suspendedCount = 0
        val targets = _uiState.value.tabs.filter { it.id != activeId && !it.isInternal && !it.isSuspended }
        if (targets.isEmpty()) return
        targets.forEach { tab ->
            webViews[tab.id]?.apply {
                stopLoading()
                loadUrl("about:blank")
                clearCache(false)
                onPause()
            }
            suspendedCount++
        }
        if (suspendedCount > 0) {
            val targetIds = targets.map { it.id }.toSet()
            _uiState.update { state ->
                state.copy(
                    tabs = state.tabs.map { tab ->
                        if (tab.id in targetIds) {
                            tab.copy(isSuspended = true, isLoading = false, progress = 0)
                        } else {
                            tab
                        }
                    },
                )
            }
        }
    }

    private fun restoreTabIfSuspended(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (!tab.isSuspended) return
        updateTab(tabId) { it.copy(isSuspended = false, isLoading = !tab.isInternal, progress = 10) }
        if (!tab.isInternal) {
            webViews[tabId]?.apply {
                onResume()
                loadUrl(tab.url)
            }
        }
    }

    private fun syncWebViewLifecycleStates(activeId: String) {
        val isExtreme = _uiState.value.settings.memoryProfile == MemoryProfile.EXTREME_4GB
        webViews.forEach { (id, wv) ->
            if (id == activeId) {
                wv.onResume()
            } else if (isExtreme) {
                wv.onPause()
            }
        }
    }

    fun setFindBarOpen(open: Boolean) {
        val activeTab = _uiState.value.activeTab
        if (open && activeTab.isInternal) {
            _uiState.update { it.copy(snackbarMessage = "Open a webpage to use Find in Page") }
            return
        }
        if (!open) {
            closeFindBar()
        } else {
            _uiState.update { it.copy(isAdShieldDialogOpen = false, isFindBarOpen = true) }
        }
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal) {
            val wv = webViews[activeTab.id]
            if (query.isBlank()) {
                wv?.clearMatches()
            } else {
                wv?.findAllAsync(query)
            }
        }
    }

    fun findNext(forward: Boolean) {
        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal && _uiState.value.findQuery.isNotBlank()) {
            webViews[activeTab.id]?.findNext(forward)
        }
    }

    fun closeFindBar() {
        val activeTab = _uiState.value.activeTab
        webViews[activeTab.id]?.clearMatches()
        _uiState.update { it.copy(isFindBarOpen = false, findQuery = "") }
    }

    fun setAdShieldDialogOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isAdShieldDialogOpen = open,
                isExtensionsMenuOpen = if (open) false else it.isExtensionsMenuOpen,
            )
        }
    }

    fun setExtensionsMenuOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isExtensionsMenuOpen = open,
                isAdShieldDialogOpen = if (open) false else it.isAdShieldDialogOpen,
            )
        }
    }

    fun toggleExtensionEnabled(id: String) {
        viewModelScope.launch {
            val current = disabledExtensionsRef.get().toMutableSet()
            val nowEnabled = if (current.contains(id)) {
                current.remove(id)
                true
            } else {
                current.add(id)
                false
            }
            val updated = current.toSet()
            disabledExtensionsRef.set(updated)
            repository.saveDisabledExtensions(updated)
            rebuildExtensions()
            val activeTab = _uiState.value.activeTab
            if (!activeTab.isInternal) {
                webViews[activeTab.id]?.reload()
            }
            _uiState.update {
                it.copy(
                    snackbarMessage = if (nowEnabled) "Enabled extension" else "Disabled extension",
                )
            }
        }
    }

    fun removeExtension(id: String) {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                extensionEngine.removeExtension(id)
            }
            val current = disabledExtensionsRef.get().toMutableSet()
            if (current.remove(id)) {
                val updated = current.toSet()
                disabledExtensionsRef.set(updated)
                repository.saveDisabledExtensions(updated)
            }
            rebuildExtensions()
            if (removed) {
                val activeTab = _uiState.value.activeTab
                if (!activeTab.isInternal) {
                    webViews[activeTab.id]?.reload()
                }
                _uiState.update { it.copy(snackbarMessage = "Removed $id") }
            }
        }
    }

    fun openExtensionOptions(id: String) {
        val port = extensionServer.port
        if (port <= 0) {
            _uiState.update { it.copy(snackbarMessage = "Extension server unavailable") }
            return
        }
        val ext = _uiState.value.installedExtensions.firstOrNull { it.id == id }
        val relPath = ext?.optionsRelPath ?: "options.html"
        val url = "http://127.0.0.1:$port/ext/${Uri.encode(id)}/$relPath"
        setExtensionsMenuOpen(false)
        navigateActiveTab(url)
    }

    fun installXpiFromUrl(slug: String, url: String) {
        if (url.isBlank() || _uiState.value.installingAddons.contains(slug)) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    installingAddons = it.installingAddons + slug,
                    storeError = null,
                    snackbarMessage = "Installing $slug…",
                )
            }
            val result = extensionEngine.installXpiFromUrl(slug, url)
            result.onSuccess { folderName ->
                val currentDisabled = disabledExtensionsRef.get().toMutableSet()
                if (currentDisabled.remove(folderName)) {
                    val updated = currentDisabled.toSet()
                    disabledExtensionsRef.set(updated)
                    repository.saveDisabledExtensions(updated)
                }
                rebuildExtensions()
                _uiState.update {
                    it.copy(
                        installingAddons = it.installingAddons - slug,
                        storeStatusMessage = "Installed $folderName! Tap the puzzle icon to open it.",
                        snackbarMessage = "Installed $folderName",
                    )
                }
            }.onFailure { err ->
                val msg = err.message ?: "Failed to install $slug"
                _uiState.update {
                    it.copy(
                        installingAddons = it.installingAddons - slug,
                        storeError = msg,
                        snackbarMessage = msg,
                    )
                }
            }
        }
    }

    fun importLocalExtension(uri: Uri, displayNameHint: String?) {
        viewModelScope.launch {
            val result = extensionEngine.importLocalUri(uri, displayNameHint)
            result.onSuccess { id ->
                val currentDisabled = disabledExtensionsRef.get().toMutableSet()
                if (currentDisabled.remove(id)) {
                    val updated = currentDisabled.toSet()
                    disabledExtensionsRef.set(updated)
                    repository.saveDisabledExtensions(updated)
                }
                rebuildExtensions()
                _uiState.update {
                    it.copy(snackbarMessage = "Imported $id")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(snackbarMessage = err.message ?: "Failed to import extension")
                }
            }
        }
    }

    fun updateStoreQuery(query: String) {
        _uiState.update { it.copy(storeQuery = query) }
    }

    fun clearStoreStatus() {
        _uiState.update { it.copy(storeStatusMessage = null, storeError = null) }
    }

    fun searchStoreAddons(query: String? = _uiState.value.storeQuery) {
        viewModelScope.launch {
            if (query != null) {
                _uiState.update { it.copy(storeQuery = query) }
            }
            _uiState.update {
                it.copy(
                    isStoreLoading = true,
                    storeError = null,
                )
            }
            val result = extensionEngine.fetchStoreAddons(query)
            result.onSuccess { items ->
                _uiState.update {
                    it.copy(
                        storeItems = items,
                        isStoreLoading = false,
                        storeError = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isStoreLoading = false,
                        storeError = err.message ?: "Could not reach addons.mozilla.org",
                    )
                }
            }
        }
    }

    fun handleWebBridgeCommand(tabId: String, rawCmd: String) {
        if (!rawCmd.startsWith("ARCHY_CMD:")) return
        val cmd = rawCmd.removePrefix("ARCHY_CMD:")
        viewModelScope.launch {
            when {
                cmd.startsWith("open_new_tab:") -> {
                    val url = cmd.removePrefix("open_new_tab:")
                    if (url.isNotBlank()) openNewTabFromWindow(url)
                }
                cmd.startsWith("navigate_active:") -> {
                    val url = cmd.removePrefix("navigate_active:")
                    if (url.isNotBlank()) navigateTab(tabId, url)
                }
                cmd.startsWith("nav_ext_options:") -> {
                    val id = cmd.removePrefix("nav_ext_options:")
                    if (id.isNotBlank()) openExtensionOptions(id)
                }
                cmd == "nav_store" -> navigateActiveTab(ArchyInternalUrls.STORE)
                cmd == "nav_extensions" -> navigateActiveTab(ArchyInternalUrls.EXTENSIONS)
                cmd == "nav_settings" -> navigateActiveTab(ArchyInternalUrls.SETTINGS)
                cmd.startsWith("install_xpi:") -> {
                    val payload = cmd.removePrefix("install_xpi:")
                    val parts = payload.split("|", limit = 2)
                    if (parts.size == 2) {
                        installXpiFromUrl(parts[0], parts[1])
                    }
                }
                cmd.startsWith("increment_blocked:") -> {
                    val count = cmd.removePrefix("increment_blocked:").toIntOrNull() ?: 1
                    onAdBlocked(tabId, count)
                }
            }
        }
    }

    private suspend fun rebuildExtensions() {
        val cache = withContext(Dispatchers.IO) {
            extensionEngine.rebuildCache(disabledExtensionsRef.get())
        }
        extensionCacheRef.set(cache)
        _uiState.update {
            it.copy(
                installedExtensions = cache.installedExtensions,
                extServerPort = extensionServer.port,
            )
        }
    }

    fun setTabSwitcherOpen(open: Boolean) {
        if (open) {
            refreshTelemetry()
        }
        _uiState.update { it.copy(isTabSwitcherOpen = open) }
    }

    fun updateSearchEngine(engine: SearchEngine) {
        updateSettings { it.copy(searchEngine = engine) }
    }

    fun updateMemoryProfile(profile: MemoryProfile) {
        updateSettings { it.copy(memoryProfile = profile) }
        refreshTelemetry()
        syncWebViewLifecycleStates(_uiState.value.activeTabId)
    }

    fun updateExtremeRamCapMb(capMb: Int) {
        updateSettings { it.copy(extremeRamCapMb = capMb) }
        refreshTelemetry()
    }

    fun updateBareMinTabMb(minMb: Int) {
        updateSettings { it.copy(bareMinTabMb = minMb) }
        refreshTelemetry()
    }

    fun updatePageZoom(zoomPercent: Int) {
        updateSettings { it.copy(pageZoomPercent = zoomPercent) }
        webViews.values.forEach { wv ->
            wv.settings.textZoom = zoomPercent
        }
    }

    fun updateUserAgentMode(mode: UserAgentMode) {
        val isDesktop = mode != UserAgentMode.DEFAULT
        updateSettings { it.copy(userAgentMode = mode, desktopMode = isDesktop) }
        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal) {
            webViews[activeTab.id]?.let { wv ->
                applyUserAgentAndReload(wv, mode.userAgent)
            }
        }
    }

    fun toggleAdShield(enabled: Boolean) {
        updateSettings { it.copy(adShieldEnabled = enabled) }
        reapplyCosmeticsOnActiveTab()
    }

    fun toggleCookieWallSkip(enabled: Boolean) {
        updateSettings { it.copy(cookieWallSkipEnabled = enabled) }
        reapplyCosmeticsOnActiveTab()
    }

    fun toggleUniversalDarkMode(enabled: Boolean) {
        updateSettings { it.copy(universalDarkMode = enabled) }
        reapplyCosmeticsOnActiveTab()
    }

    fun toggleDesktopMode(enabled: Boolean) {
        val mode = if (enabled) UserAgentMode.CHROME_DESKTOP else UserAgentMode.DEFAULT
        updateSettings { it.copy(desktopMode = enabled, userAgentMode = mode) }
        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal) {
            webViews[activeTab.id]?.let { wv ->
                applyUserAgentAndReload(wv, mode.userAgent)
            }
        }
    }

    fun toggleBlockThirdPartyCookies(enabled: Boolean) {
        updateSettings { it.copy(blockThirdPartyCookies = enabled) }
        val cm = CookieManager.getInstance()
        webViews.values.forEach { wv ->
            cm.setAcceptThirdPartyCookies(wv, !enabled)
        }
    }

    fun toggleBlockAutoplay(enabled: Boolean) {
        updateSettings { it.copy(blockAutoplay = enabled) }
        webViews.values.forEach { wv ->
            wv.settings.mediaPlaybackRequiresUserGesture = enabled
        }
    }

    fun toggleJavaScript(enabled: Boolean) {
        updateSettings { it.copy(javaScriptEnabled = enabled) }
        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal) {
            webViews[activeTab.id]?.let { wv ->
                wv.settings.javaScriptEnabled = enabled
                wv.reload()
            }
        }
    }

    fun flushRamCache() {
        webViews.values.forEach { wv ->
            wv.clearCache(true)
        }
        System.gc()
        refreshTelemetry()
        _uiState.update { it.copy(snackbarMessage = "Flushed WebView RAM cache") }
    }

    fun wipeCookies() {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
        _uiState.update { it.copy(snackbarMessage = "All cookies and site data cleared") }
    }

    fun startDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
    ) {
        val app = getApplication<Application>()
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "archy_download" }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"

        runCatching {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Archy Browser download")
                setMimeType(resolvedMime)
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                } else {
                    setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, fileName)
                }
            }
            dm.enqueue(request)
        }.onSuccess {
            val entry = DownloadEntry(
                fileName = fileName,
                url = url,
                mimeType = resolvedMime,
                startedAtMillis = System.currentTimeMillis(),
            )
            val updated = listOf(entry) + _uiState.value.downloads
            _uiState.update {
                it.copy(
                    downloads = updated,
                    snackbarMessage = "Downloading $fileName",
                )
            }
            repository.saveDownloads(updated)
        }.onFailure {
            _uiState.update {
                it.copy(snackbarMessage = "Unable to start download for $fileName")
            }
        }
    }

    fun deleteDownloadItem(id: String) {
        val updated = _uiState.value.downloads.filterNot { it.id == id }
        _uiState.update { it.copy(downloads = updated) }
        repository.saveDownloads(updated)
    }

    fun clearDownloads() {
        _uiState.update { it.copy(downloads = emptyList()) }
        repository.saveDownloads(emptyList())
    }

    private fun applyUserAgentAndReload(webView: WebView, customUserAgent: String?) {
        webView.settings.userAgentString = customUserAgent
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
        webView.reload()
    }

    fun toggleSiteWhitelist(host: String) {
        val normalized = host.lowercase().removePrefix("www.")
        val current = _uiState.value.whitelist.toMutableSet()
        if (current.contains(normalized)) {
            current.remove(normalized)
        } else {
            current.add(normalized)
        }
        val updated = current.toSet()
        whitelistRef.set(updated)
        repository.saveWhitelist(updated)
        _uiState.update { it.copy(whitelist = updated) }

        val activeTab = _uiState.value.activeTab
        if (!activeTab.isInternal && UrlUtils.extractHost(activeTab.url) == normalized) {
            updateTab(activeTab.id) { it.copy(adsBlockedOnPage = 0, isLoading = true) }
            webViews[activeTab.id]?.reload()
        }
    }

    fun toggleBookmarkForCurrentTab() {
        val tab = _uiState.value.activeTab
        if (tab.isInternal) return
        val existing = _uiState.value.bookmarks.any { it.url == tab.url }
        if (existing) {
            removeBookmark(tab.url)
        } else {
            val newEntry = BookmarkEntry(
                url = tab.url,
                title = tab.title.ifBlank { tab.url },
                addedAtMillis = System.currentTimeMillis(),
            )
            val updated = listOf(newEntry) + _uiState.value.bookmarks.filterNot { it.url == tab.url }
            _uiState.update { it.copy(bookmarks = updated) }
            repository.saveBookmarks(updated)
        }
    }

    fun removeBookmark(url: String) {
        val updated = _uiState.value.bookmarks.filterNot { it.url == url }
        _uiState.update { it.copy(bookmarks = updated) }
        repository.saveBookmarks(updated)
    }

    private fun recordHistory(url: String, title: String) {
        if (ArchyInternalUrls.isInternal(url) || url == "about:blank") return
        val cleanTitle = title.ifBlank { url }
        _uiState.update { state ->
            val deduplicated = listOf(
                HistoryEntry(
                    url = url,
                    title = cleanTitle,
                    visitedAtMillis = System.currentTimeMillis(),
                ),
            ) + state.history.filterNot { it.url == url }
            repository.saveHistory(deduplicated)
            state.copy(history = deduplicated)
        }
    }

    fun deleteHistoryItem(url: String) {
        val updated = _uiState.value.history.filterNot { it.url == url }
        _uiState.update { it.copy(history = updated) }
        repository.saveHistory(updated)
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        repository.saveHistory(emptyList())
    }

    private fun reapplyCosmeticsOnActiveTab() {
        val activeTab = _uiState.value.activeTab
        if (activeTab.isInternal) return
        val wv = webViews[activeTab.id] ?: return
        val settings = _uiState.value.settings
        val whitelist = _uiState.value.whitelist
        val extCache = extensionCacheRef.get()
        val host = UrlUtils.extractHost(activeTab.url)
        val shieldActive = (settings.adShieldEnabled || extCache.anyEnabledAdblockExt) &&
            !AdShieldEngine.isSitePaused(host, whitelist)
        val isYt = host?.contains("youtube.com") == true
        val isAmo = host?.contains("addons.mozilla.org") == true
        val script = AdShieldEngine.buildCosmeticAndSkipperScript(
            adShieldActive = shieldActive,
            cookieWallSkip = settings.cookieWallSkipEnabled,
            darkMode = settings.universalDarkMode,
            isYouTube = isYt,
            isExtreme4GbMode = settings.memoryProfile == MemoryProfile.EXTREME_4GB,
            customCss = extCache.customCss,
            customJs = extCache.customJs,
            extServerPort = extensionServer.port,
            isAmoHost = isAmo,
        )
        wv.evaluateJavascript(script, null)
    }

    private fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val updated = transform(_uiState.value.settings)
        settingsRef.set(updated)
        repository.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) transform(tab) else tab
                },
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        extensionServer.stop()
        webViews.keys.toList().forEach { destroyWebView(it) }
    }
}
