package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AdShieldEngine
import com.example.data.UrlUtils
import com.example.model.ArchyInternalUrls
import com.example.ui.BrowserViewModel
import com.example.ui.components.AdShieldDialog
import com.example.ui.components.ExtensionsMenuDialog
import com.example.ui.components.TabSwitcherSheet
import com.example.ui.components.TopBrowserBar
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartPageScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WebViewContainer
import com.example.ui.theme.ArchyBrowserTheme
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinText
import com.example.ui.theme.PlusJakartaSansFamily

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArchyBrowserTheme {
                ArchyBrowserApp()
            }
        }
    }
}

@Composable
fun ArchyBrowserApp(
    viewModel: BrowserViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeTab = uiState.activeTab
    val currentHost = UrlUtils.extractHost(activeTab.url)
    val isSitePaused = AdShieldEngine.isSitePaused(currentHost, uiState.whitelist)
    val isBookmarked = !activeTab.isInternal && uiState.bookmarks.any { it.url == activeTab.url }
    val canGoBackInUi = viewModel.canHandleBackNavigation()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = canGoBackInUi) {
        viewModel.handleBackNavigation()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CatppuccinCrust)
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val enabledExtCount = uiState.installedExtensions.count { it.enabled }
            TopBrowserBar(
                activeTab = activeTab,
                tabCount = uiState.tabs.size,
                extensionCount = enabledExtCount,
                adShieldEnabled = viewModel.isAdBlockingActiveSnapshot(),
                isSitePaused = isSitePaused,
                canNavigateBack = canGoBackInUi,
                onBackClick = { viewModel.handleBackNavigation() },
                onReloadStopClick = { viewModel.reloadOrStopActiveTab() },
                onSubmitAddress = { input -> viewModel.navigateActiveTab(input) },
                onAdShieldClick = { viewModel.setAdShieldDialogOpen(true) },
                onExtensionsClick = { viewModel.setExtensionsMenuOpen(true) },
                onTabSwitcherClick = { viewModel.setTabSwitcherOpen(true) },
                onSettingsClick = { viewModel.navigateActiveTab(ArchyInternalUrls.SETTINGS) },
            )

            if (uiState.isFindBarOpen && !activeTab.isInternal) {
                FindInPageBar(
                    query = uiState.findQuery,
                    onQueryChange = viewModel::updateFindQuery,
                    onFindPrev = { viewModel.findNext(false) },
                    onFindNext = { viewModel.findNext(true) },
                    onClose = viewModel::closeFindBar,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (activeTab.isInternal) {
                    when (ArchyInternalUrls.normalize(activeTab.url)) {
                        ArchyInternalUrls.SETTINGS -> SettingsScreen(
                            settings = uiState.settings,
                            telemetry = uiState.ramTelemetry,
                            onSelectMemoryProfile = viewModel::updateMemoryProfile,
                            onSelectExtremeCapMb = viewModel::updateExtremeRamCapMb,
                            onSelectBareMinTabMb = viewModel::updateBareMinTabMb,
                            onFlushRamCache = viewModel::flushRamCache,
                            onSelectSearchEngine = viewModel::updateSearchEngine,
                            onSelectPageZoom = viewModel::updatePageZoom,
                            onSelectUserAgentMode = viewModel::updateUserAgentMode,
                            onToggleAdShield = viewModel::toggleAdShield,
                            onToggleCookieWallSkip = viewModel::toggleCookieWallSkip,
                            onToggleUniversalDarkMode = viewModel::toggleUniversalDarkMode,
                            onToggleDesktopMode = viewModel::toggleDesktopMode,
                            onToggleBlockThirdPartyCookies = viewModel::toggleBlockThirdPartyCookies,
                            onToggleBlockAutoplay = viewModel::toggleBlockAutoplay,
                            onToggleJavaScript = viewModel::toggleJavaScript,
                            onWipeCookies = viewModel::wipeCookies,
                            onOpenDownloads = { viewModel.navigateActiveTab(ArchyInternalUrls.DOWNLOADS) },
                            onOpenExtensions = { viewModel.navigateActiveTab(ArchyInternalUrls.EXTENSIONS) },
                            onOpenStore = { viewModel.navigateActiveTab(ArchyInternalUrls.STORE) },
                        )

                        ArchyInternalUrls.EXTENSIONS -> ExtensionsScreen(
                            settings = uiState.settings,
                            installedExtensions = uiState.installedExtensions,
                            onOpenStore = { viewModel.navigateActiveTab(ArchyInternalUrls.STORE) },
                            onOpenSettings = { viewModel.navigateActiveTab(ArchyInternalUrls.SETTINGS) },
                            onToggleAdShield = viewModel::toggleAdShield,
                            onToggleUniversalDarkMode = viewModel::toggleUniversalDarkMode,
                            onToggleExtensionEnabled = viewModel::toggleExtensionEnabled,
                            onOpenExtensionOptions = viewModel::openExtensionOptions,
                            onRemoveExtension = viewModel::removeExtension,
                            onImportLocalFile = viewModel::importLocalExtension,
                        )

                        ArchyInternalUrls.STORE -> StoreScreen(
                            query = uiState.storeQuery,
                            items = uiState.storeItems,
                            installedExtensions = uiState.installedExtensions,
                            installingAddons = uiState.installingAddons,
                            isLoading = uiState.isStoreLoading,
                            statusMessage = uiState.storeStatusMessage,
                            errorMessage = uiState.storeError,
                            onQueryChange = viewModel::updateStoreQuery,
                            onSearch = { q -> viewModel.searchStoreAddons(q) },
                            onInstallAddon = viewModel::installXpiFromUrl,
                            onOpenExtensionsManager = { viewModel.navigateActiveTab(ArchyInternalUrls.EXTENSIONS) },
                            onOpenSettings = { viewModel.navigateActiveTab(ArchyInternalUrls.SETTINGS) },
                        )

                        ArchyInternalUrls.HISTORY -> HistoryScreen(
                            history = uiState.history,
                            onOpenUrl = { url -> viewModel.navigateActiveTab(url) },
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearHistory,
                        )

                        ArchyInternalUrls.BOOKMARKS -> BookmarksScreen(
                            bookmarks = uiState.bookmarks,
                            onOpenUrl = { url -> viewModel.navigateActiveTab(url) },
                            onDeleteBookmark = viewModel::removeBookmark,
                        )

                        ArchyInternalUrls.DOWNLOADS -> DownloadsScreen(
                            downloads = uiState.downloads,
                            onDeleteItem = viewModel::deleteDownloadItem,
                            onClearAll = viewModel::clearDownloads,
                        )

                        else -> StartPageScreen(
                            settings = uiState.settings,
                            onNavigate = { target -> viewModel.navigateActiveTab(target) },
                        )
                    }
                } else {
                    WebViewContainer(
                        tab = activeTab,
                        settings = uiState.settings,
                        viewModel = viewModel,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = CatppuccinBase,
                contentColor = CatppuccinText,
                shape = RoundedCornerShape(14.dp),
            )
        }
    }

    if (uiState.isAdShieldDialogOpen) {
        AdShieldDialog(
            activeTab = activeTab,
            settings = uiState.settings,
            totalAdsBlocked = uiState.totalAdsBlocked,
            isSitePaused = isSitePaused,
            isBookmarked = isBookmarked,
            onDismiss = { viewModel.setAdShieldDialogOpen(false) },
            onToggleUniversalDarkMode = viewModel::toggleUniversalDarkMode,
            onToggleDesktopMode = viewModel::toggleDesktopMode,
            onToggleBookmark = viewModel::toggleBookmarkForCurrentTab,
            onToggleSiteWhitelist = viewModel::toggleSiteWhitelist,
            onPickElement = viewModel::triggerElementPicker,
            onOpenFindInPage = { viewModel.setFindBarOpen(true) },
        )
    }

    if (uiState.isExtensionsMenuOpen) {
        ExtensionsMenuDialog(
            activeTab = activeTab,
            settings = uiState.settings,
            installedExtensions = uiState.installedExtensions,
            extServerPort = uiState.extServerPort,
            totalAdsBlocked = uiState.totalAdsBlocked,
            isSitePaused = isSitePaused,
            onDismiss = { viewModel.setExtensionsMenuOpen(false) },
            onToggleAdShield = viewModel::toggleAdShield,
            onToggleUniversalDarkMode = viewModel::toggleUniversalDarkMode,
            onToggleCookieWallSkip = viewModel::toggleCookieWallSkip,
            onToggleSiteWhitelist = viewModel::toggleSiteWhitelist,
            onPickElement = viewModel::triggerElementPicker,
            onToggleExtensionEnabled = viewModel::toggleExtensionEnabled,
            onOpenExtensionOptions = viewModel::openExtensionOptions,
            onOpenStore = { viewModel.navigateActiveTab(ArchyInternalUrls.STORE) },
            onOpenExtensionsManager = { viewModel.navigateActiveTab(ArchyInternalUrls.EXTENSIONS) },
            onOpenUrlInNewTab = viewModel::openNewTabFromWindow,
            onBridgeCommand = { cmd -> viewModel.handleWebBridgeCommand(activeTab.id, cmd) },
        )
    }

    if (uiState.isExtensionsMenuOpen) {
        ExtensionsMenuDialog(
            activeTab = activeTab,
            settings = uiState.settings,
            installedExtensions = uiState.installedExtensions,
            extServerPort = uiState.extServerPort,
            totalAdsBlocked = uiState.totalAdsBlocked,
            isSitePaused = isSitePaused,
            onDismiss = { viewModel.setExtensionsMenuOpen(false) },
            onToggleAdShield = viewModel::toggleAdShield,
            onToggleUniversalDarkMode = viewModel::toggleUniversalDarkMode,
            onToggleCookieWallSkip = viewModel::toggleCookieWallSkip,
            onToggleSiteWhitelist = viewModel::toggleSiteWhitelist,
            onPickElement = viewModel::triggerElementPicker,
            onToggleExtensionEnabled = viewModel::toggleExtensionEnabled,
            onOpenExtensionOptions = viewModel::openExtensionOptions,
            onOpenStore = { viewModel.navigateActiveTab(ArchyInternalUrls.STORE) },
            onOpenExtensionsManager = { viewModel.navigateActiveTab(ArchyInternalUrls.EXTENSIONS) },
            onOpenUrlInNewTab = viewModel::openNewTabFromWindow,
            onBridgeCommand = { cmd -> viewModel.handleWebBridgeCommand(activeTab.id, cmd) },
        )
    }

    if (uiState.isTabSwitcherOpen) {
        TabSwitcherSheet(
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            settings = uiState.settings,
            telemetry = uiState.ramTelemetry,
            canOpenNewTab = uiState.canOpenNewTab,
            closedTabsCount = uiState.closedTabs.size,
            onDismiss = { viewModel.setTabSwitcherOpen(false) },
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onOpenNewTab = { viewModel.openNewTab() },
            onReopenClosedTab = viewModel::reopenClosedTab,
        )
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = CatppuccinMantle,
        border = BorderStroke(1.dp, CatppuccinSurface0),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = CatppuccinBlue,
                modifier = Modifier.size(18.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Find in page…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatppuccinSubtext0,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CatppuccinText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                    ),
                    cursorBrush = SolidColor(CatppuccinBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("find_in_page_input"),
                )
            }
            IconButton(
                onClick = onFindPrev,
                modifier = Modifier.testTag("find_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Previous match",
                    tint = CatppuccinText,
                )
            }
            IconButton(
                onClick = onFindNext,
                modifier = Modifier.testTag("find_next_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Next match",
                    tint = CatppuccinText,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("find_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close find bar",
                    tint = CatppuccinSubtext0,
                )
            }
        }
    }
}
