package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AdShieldEngine
import com.example.data.UrlUtils
import com.example.model.ArchyInternalUrls
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.MemoryProfile
import com.example.model.UserAgentMode
import com.example.ui.BrowserViewModel

private class ArchyJsBridge(
    private val tabId: String,
    private val viewModel: BrowserViewModel,
) {
    @JavascriptInterface
    fun incrementBlocked(count: Int) {
        viewModel.onAdBlocked(tabId, count)
    }

    @JavascriptInterface
    fun installXpi(slug: String, url: String) {
        viewModel.installXpiFromUrl(slug, url)
    }

    @JavascriptInterface
    fun handleCommand(cmd: String) {
        viewModel.handleWebBridgeCommand(tabId, cmd)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    tab: BrowserTab,
    settings: BrowserSettings,
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier,
) {
    key(tab.id) {
        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { context ->
                val existing = viewModel.getWebView(tab.id)
                val webView = if (existing != null) {
                    (existing.parent as? ViewGroup)?.removeView(existing)
                    existing
                } else {
                    WebView(context).apply {
                        setBackgroundColor(Color.parseColor("#11111B"))
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        configureWebSettings(this, settings)
                        addJavascriptInterface(ArchyJsBridge(tab.id, viewModel), "ArchyBridge")

                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            viewModel.startDownload(url, userAgent, contentDisposition, mimeType)
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                viewModel.onProgressChanged(tab.id, newProgress)
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) {
                                    if (title.startsWith("ARCHY_CMD:")) {
                                        viewModel.handleWebBridgeCommand(tab.id, title)
                                    } else {
                                        viewModel.onTitleReceived(tab.id, title)
                                    }
                                }
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?,
                            ): Boolean {
                                val hitTestUrl = view?.hitTestResult?.extra
                                if (!hitTestUrl.isNullOrBlank() &&
                                    (hitTestUrl.startsWith("http://") || hitTestUrl.startsWith("https://"))
                                ) {
                                    viewModel.openNewTabFromWindow(hitTestUrl)
                                    return false
                                }
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val tempWebView = WebView(context)
                                tempWebView.webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        v: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val targetUrl = request?.url?.toString()
                                        if (!targetUrl.isNullOrBlank()) {
                                            viewModel.openNewTabFromWindow(targetUrl)
                                        }
                                        tempWebView.destroy()
                                        return true
                                    }
                                }
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val target = request?.url?.toString() ?: return false
                                if (ArchyInternalUrls.isInternal(target)) {
                                    viewModel.navigateTab(tab.id, target)
                                    return true
                                }
                                val scheme = request.url?.scheme?.lowercase()
                                return scheme != "http" && scheme != "https"
                            }

                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): WebResourceResponse? {
                                val reqUrl = request?.url?.toString() ?: return null
                                val snapshotWhitelist = viewModel.getWhitelistSnapshot()
                                val pageHost = viewModel.getPageHost(tab.id)

                                if (AdShieldEngine.shouldBlockRequest(
                                        requestUrl = reqUrl,
                                        pageHost = pageHost,
                                        adShieldEnabled = viewModel.isAdBlockingActiveSnapshot(),
                                        whitelist = snapshotWhitelist,
                                        extraBlockedDomains = viewModel.getExtraBlockedDomainsSnapshot(),
                                    )
                                ) {
                                    viewModel.onAdBlocked(tab.id)
                                    return AdShieldEngine.emptyResponse()
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onPageStarted(
                                view: WebView?,
                                url: String?,
                                favicon: Bitmap?,
                            ) {
                                if (!url.isNullOrBlank()) {
                                    viewModel.onPageStarted(tab.id, url)
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (view == null || url.isNullOrBlank()) return
                                viewModel.onPageFinished(
                                    tabId = tab.id,
                                    url = url,
                                    canGoBack = view.canGoBack(),
                                    canGoForward = view.canGoForward(),
                                )
                                val currentSettings = viewModel.getSettingsSnapshot()
                                val whitelist = viewModel.getWhitelistSnapshot()
                                val extCache = viewModel.getExtensionCacheSnapshot()
                                val host = UrlUtils.extractHost(url)
                                val isLocalExtHost = host == "127.0.0.1" || host == "localhost"
                                if (isLocalExtHost) return

                                val shieldActive = (currentSettings.adShieldEnabled || extCache.anyEnabledAdblockExt) &&
                                    !AdShieldEngine.isSitePaused(host, whitelist)
                                val isYt = host?.contains("youtube.com") == true
                                val isAmo = host?.contains("addons.mozilla.org") == true
                                val script = AdShieldEngine.buildCosmeticAndSkipperScript(
                                    adShieldActive = shieldActive,
                                    cookieWallSkip = currentSettings.cookieWallSkipEnabled,
                                    darkMode = currentSettings.universalDarkMode,
                                    isYouTube = isYt,
                                    isExtreme4GbMode = currentSettings.memoryProfile == MemoryProfile.EXTREME_4GB,
                                    customCss = extCache.customCss,
                                    customJs = extCache.customJs,
                                    extServerPort = viewModel.getExtServerPort(),
                                    isAmoHost = isAmo,
                                )
                                view.evaluateJavascript(script, null)
                            }
                        }
                        viewModel.registerWebView(tab.id, this)
                    }
                }

                if (!tab.isInternal && !tab.isSuspended && webView.url != tab.url) {
                    webView.loadUrl(tab.url)
                }
                webView
            },
            update = { webView ->
                configureDynamicSettings(webView, settings)
                if (!tab.isInternal && !tab.isSuspended && (webView.url == null || webView.url == "about:blank")) {
                    webView.loadUrl(tab.url)
                }
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureWebSettings(webView: WebView, settings: BrowserSettings) {
    webView.settings.apply {
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        setSupportMultipleWindows(true)
        domStorageEnabled = true
        databaseEnabled = true
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        allowFileAccess = false
        allowContentAccess = false
    }
    configureDynamicSettings(webView, settings)
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureDynamicSettings(webView: WebView, settings: BrowserSettings) {
    val desiredUa = if (settings.userAgentMode != UserAgentMode.DEFAULT) {
        settings.userAgentMode.userAgent
    } else if (settings.desktopMode) {
        UserAgentMode.CHROME_DESKTOP.userAgent
    } else {
        null
    }

    webView.settings.apply {
        javaScriptEnabled = settings.javaScriptEnabled
        mediaPlaybackRequiresUserGesture = settings.blockAutoplay
        textZoom = settings.pageZoomPercent
        if (userAgentString != desiredUa &&
            (desiredUa != null ||
                userAgentString == UserAgentMode.CHROME_DESKTOP.userAgent ||
                userAgentString == UserAgentMode.FIREFOX.userAgent)
        ) {
            userAgentString = desiredUa
        }
        cacheMode = when (settings.memoryProfile) {
            MemoryProfile.EXTREME_4GB -> WebSettings.LOAD_NO_CACHE
            MemoryProfile.BALANCED_8GB -> WebSettings.LOAD_DEFAULT
            MemoryProfile.PERFORMANCE_16GB -> WebSettings.LOAD_CACHE_ELSE_NETWORK
        }
    }
    CookieManager.getInstance().setAcceptThirdPartyCookies(
        webView,
        !settings.blockThirdPartyCookies,
    )
}
