package com.example.data

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.model.ArchyInternalUrls
import com.example.model.SearchEngine
import java.io.ByteArrayInputStream

object UrlUtils {
    private val domainRegex = Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d+)?(/.*)?$")
    private val localhostRegex = Regex("^localhost(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)

    fun resolveInput(rawInput: String, searchEngine: SearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ArchyInternalUrls.START
        if (ArchyInternalUrls.isInternal(trimmed)) {
            return ArchyInternalUrls.normalize(trimmed)
        }
        val lower = trimmed.lowercase()
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return trimmed
        }
        if (!trimmed.contains(' ') &&
            (domainRegex.matches(trimmed) || localhostRegex.matches(trimmed))
        ) {
            return "https://$trimmed"
        }
        return searchEngine.buildSearchUrl(trimmed)
    }

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank() || ArchyInternalUrls.isInternal(url)) return null
        return runCatching {
            Uri.parse(url).host?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}

object AdShieldEngine {

    // Protected core hosts from Archy v1.2.2 so YouTube/Google streams & auth never break
    private val safeCoreHosts = setOf(
        "youtube.com", "m.youtube.com", "music.youtube.com",
        "ytimg.com", "s.ytimg.com", "i.ytimg.com", "googlevideo.com", "youtube-nocookie.com",
        "google.com", "accounts.google.com", "apis.google.com",
        "gstatic.com", "fonts.gstatic.com", "googleapis.com", "fonts.googleapis.com",
        "googleusercontent.com", "ggpht.com", "github.com", "addons.mozilla.org",
    )

    // Expanded domain blocklist ported & hardened from Archy Rust firewall.js
    private val blockedDomains = setOf(
        "googlesyndication.com", "googleadservices.com", "doubleclick.net", "adservice.google.com",
        "google-analytics.com", "googleanalytics.com", "analytics.google.com", "googletagservices.com",
        "googletagmanager.com", "pagead2.googlesyndication.com", "tpc.googlesyndication.com",
        "adtago.s3.amazonaws.com", "analyticsengine.s3.amazonaws.com", "analytics.s3.amazonaws.com",
        "advice-ads.s3.amazonaws.com", "affiliationjs.s3.amazonaws.com", "advertising-api-eu.amazon.com",
        "amazon-adsystem.com", "aax.amazon-adsystem.com", "c.amazon-adsystem.com",
        "ads.yahoo.com", "analytics.yahoo.com", "geo.yahoo.com", "udc.yahoo.com", "udcm.yahoo.com",
        "analytics.query.yahoo.com", "partnerads.ysm.yahoo.com", "log.fc.yahoo.com", "gemini.yahoo.com",
        "adtech.yahooinc.com", "media.net", "adservetx.media.net", "static.media.net",
        "appmetrica.yandex.com", "appmetrica.yandex.net", "appmetrica.yandex.ru", "extmaps-api.yandex.net",
        "analytics.mobile.yandex.net", "banners.mobile.yandex.net", "banners-slb.mobile.yandex.net",
        "startup.mobile.yandex.net", "offerwall.yandex.net", "adfox.yandex.ru", "adsdk.yandex.ru",
        "an.yandex.ru", "awaps.yandex.ru", "awsync.yandex.ru", "bs.yandex.ru", "bs-meta.yandex.ru",
        "sender.yandex.ru", "share.yandex.ru", "yandexadexchange.net", "metrika.yandex.ru", "mc.yandex.ru",
        "hotjar.com", "api-hotjar.com", "hotjar-analytics.com", "hotjar.io", "static.hotjar.com",
        "mouseflow.com", "cdn.mouseflow.com", "freshmarketer.com", "luckyorange.com", "luckyorange.net",
        "upload.luckyorange.net", "cs.luckyorange.net", "settings.luckyorange.net",
        "stats.wp.com", "bugsnag.com", "notify.bugsnag.com", "sessions.bugsnag.com", "api.bugsnag.com",
        "sentry.io", "sentry-cdn.com", "getsentry.com", "browser.sentry-cdn.com", "app.getsentry.com",
        "pixel.facebook.com", "an.facebook.com", "connect.facebook.net",
        "ads-api.tiktok.com", "analytics.tiktok.com", "ads-sg.tiktok.com", "analytics-sg.tiktok.com",
        "business-api.tiktok.com", "ads.tiktok.com", "log.byteoversea.com",
        "ads-twitter.com", "ads-api.twitter.com", "analytics.twitter.com", "static.ads-twitter.com",
        "ads.linkedin.com", "pointdrive.linkedin.com", "px.ads.linkedin.com",
        "events.reddit.com", "events.redditmedia.com", "d.reddit.com", "alb.reddit.com",
        "ads.pinterest.com", "log.pinterest.com", "analytics.pinterest.com", "trk.pinterest.com",
        "ads.youtube.com", "ad.xiaomi.com", "chat.xiaomi.net", "mistat.xiaomi.com",
        "mistat.intl.xiaomi.com", "mistat.india.xiaomi.com", "mistat.rus.xiaomi.com",
        "tracking.miui.com", "sa.api.intl.miui.com", "tracking.intl.miui.com",
        "tracking.india.miui.com", "tracking.rus.miui.com", "data.mistat.xiaomi.com",
        "data.mistat.india.xiaomi.com", "data.mistat.rus.xiaomi.com",
        "data.hicloud.com", "grs.hicloud.com", "logservice.hicloud.com", "logservice1.hicloud.com",
        "logbak.hicloud.com", "metrics.data.hicloud.com", "metrics2.data.hicloud.com",
        "iot-eu-logser.realme.com", "iot-logser.realme.com", "bdapi-ads.realmemobile.com",
        "bdapi-in-ads.realmemobile.com", "adsfs.oppomobile.com", "adx.ads.oppomobile.com",
        "ck.ads.oppomobile.com", "data.ads.oppomobile.com", "oppomobile.com",
        "open.oneplus.net", "click.oneplus.cn", "samsungadhub.com", "samsungads.com",
        "smetrics.samsung.com", "nmetrics.samsung.com", "112.2o7.net", "business.samsungusa.com",
        "analytics.samsungknox.com", "bigdata.ssp.samsung.com", "analytics-api.samsunghealthcn.com",
        "config.samsungads.com", "iadsdk.apple.com", "metrics.icloud.com", "metrics.mzstatic.com",
        "api-adservices.apple.com", "books-analytics-events.apple.com", "weather-analytics-events.apple.com",
        "notes-analytics-events.apple.com", "unityads.unity3d.com", "cdp.cloud.unity3d.com",
        "config.uca.cloud.unity3d.com", "webview.unityads.unity3d.com", "adserver.unityads.unity3d.com",
        "scorecardresearch.com", "sb.scorecardresearch.com", "b.scorecardresearch.com",
        "quantserve.com", "pixel.quantserve.com", "quantcast.com",
        "outbrain.com", "widgets.outbrain.com",
        "taboola.com", "cdn.taboola.com", "trc.taboola.com", "criteo.com", "criteo.net",
        "static.criteo.net", "gum.criteo.com", "rubiconproject.com", "fastlane.rubiconproject.com",
        "pubmatic.com", "ads.pubmatic.com", "openx.net", "adnxs.com", "ib.adnxs.com",
        "moatads.com", "z.moatads.com", "smartadserver.com", "popads.net", "popcash.net",
        "propellerads.com", "exoclick.com", "mgid.com", "revcontent.com", "teads.tv",
        "clarity.ms", "mixpanel.com", "api.mixpanel.com", "amplitude.com", "api.amplitude.com",
        "segment.io", "segment.com", "cdn.segment.com", "api.segment.io", "appsflyer.com",
        "adjust.com", "app.adjust.com", "branch.io", "api.branch.io", "onesignal.com",
        "mediavine.com", "adcolony.com", "applovin.com", "zedo.com", "bidswitch.net",
        "casalemedia.com", "advertising.com", "yieldmo.com", "sharethrough.com",
        "doubleverify.com", "adsafeprotected.com", "adform.net", "adroll.com",
        "buysellads.com", "carbonads.com", "indexww.com", "omnitagjs.com",
        "33across.com", "triplelift.com", "gumgum.com", "kargo.com",
        "bat.bing.com", "newrelic.com", "nr-data.net", "onetrust.com", "cookielaw.org",
    )

    private val blockedPathSubstrings = listOf(
        "/pagead.js",
        "/pagead/",
        "/ads.js",
        "/adframe.js",
        "/adserver",
        "/advert.js",
        "/advertising.js",
        "/prebid.js",
        "/show_ads.js",
        "/adsbygoogle.js",
        "/gpt.js",
        "/analytics.js",
        "/gtm.js",
        "/gtag/js",
        "/fbevents.js",
        "/bat.js",
        "/quant.js",
        "/uel/ad",
        "/pubads_impl",
        "/ads/ga-audiences",
        "/ad_status.js",
    )

    fun isValidFilterHostname(host: String): Boolean {
        if (host.length < 4 || host.lenAboveMax()) return false
        if (!host.contains('.')) return false
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false
        val clean = host.removePrefix("www.")
        if (safeCoreHosts.contains(clean)) return false
        return host.all { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
    }

    private fun String.lenAboveMax(): Boolean = this.length > 75

    fun isSitePaused(pageHost: String?, whitelist: Set<String>): Boolean {
        if (pageHost.isNullOrBlank()) return false
        val normalized = pageHost.lowercase().removePrefix("www.")
        return whitelist.contains(normalized)
    }

    fun shouldBlockRequest(
        requestUrl: String,
        pageHost: String?,
        adShieldEnabled: Boolean,
        whitelist: Set<String>,
        extraBlockedDomains: Set<String> = emptySet(),
    ): Boolean {
        if (!adShieldEnabled) return false
        if (isSitePaused(pageHost, whitelist)) return false

        val lower = requestUrl.lowercase()
        if (lower.startsWith("archy://") ||
            lower.startsWith("data:") ||
            lower.startsWith("blob:") ||
            lower.startsWith("about:") ||
            lower.startsWith("javascript:")
        ) {
            return false
        }

        val uri = runCatching { Uri.parse(lower) }.getOrNull() ?: return false
        val host = uri.host?.removePrefix("www.") ?: return false

        if (host == "127.0.0.1" || host == "localhost") {
            return false
        }

        val normalizedPageHost = pageHost?.lowercase()?.removePrefix("www.")
        if (!normalizedPageHost.isNullOrBlank() && host == normalizedPageHost) {
            val path = uri.path ?: ""
            return blockedPathSubstrings.any { path.contains(it) }
        }

        if (safeCoreHosts.contains(host)) {
            return false
        }

        if (isBlockedHost(host, extraBlockedDomains)) {
            return true
        }

        val path = uri.path ?: ""
        return blockedPathSubstrings.any { path.contains(it) }
    }

    private fun isBlockedHost(host: String, extraBlockedDomains: Set<String>): Boolean {
        if (blockedDomains.contains(host) || extraBlockedDomains.contains(host)) return true
        var dotIdx = host.indexOf('.')
        while (dotIdx != -1 && dotIdx + 1 < host.length) {
            val parent = host.substring(dotIdx + 1)
            if (blockedDomains.contains(parent) || extraBlockedDomains.contains(parent)) return true
            dotIdx = host.indexOf('.', dotIdx + 1)
        }
        return false
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0)),
        )
    }

    fun buildCosmeticAndSkipperScript(
        adShieldActive: Boolean,
        cookieWallSkip: Boolean,
        darkMode: Boolean,
        isYouTube: Boolean,
        isExtreme4GbMode: Boolean = false,
        customCss: String = "",
        customJs: String = "",
        extServerPort: Int = 0,
        isAmoHost: Boolean = false,
    ): String {
        val adCss = if (adShieldActive) {
            """
            .adbox, .banner_ads, .banner-ads, .adsbox, .textads, .ad-unit, .ad-zone, .ad-space,
            .ad-banner, .ad-container, .ad-wrapper, .ad-slot, .adsbygoogle, ins.adsbygoogle,
            .ad-placeholder, .ad-placement, .ad-sidebar, .ad-leaderboard, #ad-tester, #ads-banner,
            .ad, .ads, [id^="div-gpt-ad"], [id*="google_ads"], [data-ad-client], [data-ad-slot],
            [data-ad-unit], [data-google-query-id], .sponsor-box, [class*="sponsored-post"],
            [class*="taboola"], [id*="taboola"], [class*="outbrain"], [id*="outbrain"],
            iframe[src*="doubleclick.net"], iframe[src*="googlesyndication.com"], iframe[id*="google_ads"],
            .ytp-ad-overlay-container, .ytp-ad-message-container, .ytp-ad-text-overlay, .ytp-ad-player-overlay,
            ytd-companion-slot-renderer, ytd-display-ad-renderer, ytd-ad-slot-renderer,
            ytd-in-feed-ad-layout-renderer, ytd-promoted-sparkles-web-renderer,
            ytm-promoted-sparkles-web-renderer, #player-ads {
                display: none !important;
                height: 0px !important;
                min-height: 0px !important;
                max-height: 0px !important;
                width: 0px !important;
                visibility: hidden !important;
                opacity: 0 !important;
                pointer-events: none !important;
                overflow: hidden !important;
            }
            """.trimIndent()
        } else {
            ""
        }

        val cookieCss = if (cookieWallSkip) {
            """
            #onetrust-banner-sdk, #onetrust-consent-sdk, .onetrust-pc-dark-filter,
            .qc-cmp2-container, #CybotCookiebotDialog, #CybotCookiebotDialogBodyUnderlay,
            .cc-window, .cc-banner, .cookie-banner, .cookie-consent,
            [id*="cookie-banner" i], [id*="cookie-consent" i], [id*="cookieConsent" i],
            [class*="cookie-banner" i], [class*="cookie-consent" i], [class*="cookieModal" i],
            [aria-label*="cookie" i][role="dialog"], .fc-consent-root {
                display: none !important;
                visibility: hidden !important;
                opacity: 0 !important;
                pointer-events: none !important;
            }
            html, body {
                overflow: auto !important;
                position: static !important;
            }
            """.trimIndent()
        } else {
            ""
        }

        val darkCss = if (darkMode) {
            """
            html {
                filter: invert(0.92) hue-rotate(180deg) !important;
                background-color: #11111B !important;
            }
            img, video, picture, svg, canvas, iframe, [style*="background-image"] {
                filter: invert(1) hue-rotate(180deg) !important;
            }
            """.trimIndent()
        } else {
            ""
        }

        val lazyImgJs = if (isExtreme4GbMode) {
            """
            try {
                document.querySelectorAll('img').forEach(function(img) {
                    img.loading = 'lazy';
                    img.decoding = 'async';
                });
            } catch (_) {}
            """.trimIndent()
        } else {
            ""
        }

        // Anti-adblock stub shims + sendBeacon JS firewall + DOM ad counter from Archy Rust
        val jsShims = if (adShieldActive) {
            """
            if (!window.__archyJsShimsInstalled) {
                window.__archyJsShimsInstalled = true;
                try {
                    if (!window.adsbygoogle) window.adsbygoogle = { loaded: true, push: function() {} };
                    if (!window.googletag) {
                        window.googletag = {
                            cmd: [],
                            apiReady: true,
                            pubads: function() {
                                return { enableSingleRequest: function(){}, setTargeting: function(){}, refresh: function(){} };
                            },
                            enableServices: function() {}
                        };
                    }
                    if (navigator && navigator.sendBeacon) {
                        const origBeacon = navigator.sendBeacon;
                        navigator.sendBeacon = function(url, data) {
                            const u = String(url || '').toLowerCase();
                            if (u.includes('google-analytics') || u.includes('doubleclick') || u.includes('fbevents') || u.includes('pixel')) {
                                if (window.ArchyBridge) window.ArchyBridge.incrementBlocked(1);
                                return false;
                            }
                            return origBeacon.apply(this, arguments);
                        };
                    }
                } catch (_) {}
            }
            if (!window.__archyDomAdCounter) {
                let reportedDomAds = 0;
                window.__archyDomAdCounter = setInterval(function() {
                    try {
                        const ads = document.querySelectorAll('.adbox,.banner_ads,.adsbox,.textads,iframe[src*="ads"],iframe[id*="google_ads"],[id^="div-gpt-ad"],.adsbygoogle,ytd-display-ad-renderer,ytd-ad-slot-renderer');
                        if (ads.length > reportedDomAds) {
                            const diff = ads.length - reportedDomAds;
                            reportedDomAds = ads.length;
                            if (window.ArchyBridge) window.ArchyBridge.incrementBlocked(diff);
                        }
                    } catch (_) {}
                }, 1200);
            }
            """.trimIndent()
        } else {
            ""
        }

        val ytSkipper = if (adShieldActive && isYouTube) {
            """
            if (!window.__archyYtSkipperInstalled) {
                window.__archyYtSkipperInstalled = true;
                const skipYtAds = () => {
                    try {
                        const skipSelectors = [
                            '.ytp-ad-skip-button',
                            '.ytp-ad-skip-button-modern',
                            '.ytp-skip-ad-button',
                            '.ytp-ad-overlay-close-button',
                            'button[class*="skip"]'
                        ];
                        for (const sel of skipSelectors) {
                            const btn = document.querySelector(sel);
                            if (btn) btn.click();
                        }
                        const adVideo = document.querySelector('.ad-showing video');
                        if (adVideo) {
                            adVideo.muted = true;
                            if (isFinite(adVideo.duration) && adVideo.duration > 0) {
                                adVideo.currentTime = adVideo.duration;
                            } else {
                                adVideo.playbackRate = 16.0;
                            }
                        }
                    } catch (_) {}
                };
                setInterval(skipYtAds, 350);
                const obs = new MutationObserver(skipYtAds);
                if (document.documentElement) {
                    obs.observe(document.documentElement, { childList: true, subtree: true });
                }
            }
            """.trimIndent()
        } else {
            ""
        }

        val amoBridge = if (isAmoHost) {
            """
            if (!window.__archyAmoBridge) {
                window.__archyAmoBridge = true;
                document.addEventListener('click', function(e) {
                    var a = e.target && e.target.closest ? e.target.closest('a.AMInstallButton-button, a[href*=".xpi"]') : null;
                    if (a) {
                        e.preventDefault();
                        e.stopPropagation();
                        if (a.href && a.href.indexOf('.xpi') !== -1) {
                            var slug = location.pathname.split('/addon/')[1] ? location.pathname.split('/addon/')[1].split('/')[0] : 'firefox_addon';
                            if (window.ArchyBridge && window.ArchyBridge.installXpi) {
                                window.ArchyBridge.installXpi(slug, a.href);
                            }
                            return;
                        }
                        var m = location.pathname.match(/\/addon\/([^\/]+)/);
                        if (m && m[1]) {
                            fetch('https://addons.mozilla.org/api/v5/addons/addon/' + m[1] + '/')
                                .then(function(r) { return r.json(); })
                                .then(function(d) {
                                    if (d && d.current_version && d.current_version.file && d.current_version.file.url) {
                                        if (window.ArchyBridge && window.ArchyBridge.installXpi) {
                                            window.ArchyBridge.installXpi(m[1], d.current_version.file.url);
                                        }
                                    }
                                });
                        }
                    }
                }, true);
            }
            """.trimIndent()
        } else {
            ""
        }

        val webExtShim = if (customJs.isNotBlank()) {
            """
            window.__archyExtServerPort = $extServerPort;
            ${ExtensionEngine.WEBEXT_POLYFILL_JS}
            $customJs
            """.trimIndent()
        } else {
            ""
        }

        return """
            (function() {
                function upsertStyle(id, cssText) {
                    var el = document.getElementById(id);
                    if (!cssText) {
                        if (el) el.remove();
                        return;
                    }
                    if (!el) {
                        el = document.createElement('style');
                        el.id = id;
                        (document.head || document.documentElement).appendChild(el);
                    }
                    el.textContent = cssText;
                }
                upsertStyle('archy-adshield-style', ${quoteJs(adCss)});
                upsertStyle('archy-cookie-style', ${quoteJs(cookieCss)});
                upsertStyle('archy-dark-style', ${quoteJs(darkCss)});
                upsertStyle('archy-ext-style', ${quoteJs(customCss)});
                $jsShims
                $ytSkipper
                $lazyImgJs
                $amoBridge
                $webExtShim
            })();
        """.trimIndent()
    }

    // Touch-friendly adaptation of Archy element_picker.js
    fun buildElementPickerScript(): String {
        return """
            (function() {
                if (window.__archyPickerActive) return;
                window.__archyPickerActive = true;
                let lastEl = null;
                let prevOutline = '';

                const banner = document.createElement('div');
                banner.style.cssText = 'position:fixed;top:12px;left:50%;transform:translateX(-50%);background:#1e1e2e;color:#89b4fa;border:2px solid #89b4fa;padding:8px 14px;border-radius:12px;font-family:system-ui,sans-serif;font-weight:700;font-size:13px;z-index:2147483647;box-shadow:0 6px 16px rgba(0,0,0,0.45);display:flex;align-items:center;gap:10px;max-width:92vw;';
                const msg = document.createElement('span');
                msg.textContent = 'Archy Element Blocker: Tap any element to hide';
                const cancelBtn = document.createElement('button');
                cancelBtn.textContent = 'Cancel';
                cancelBtn.style.cssText = 'background:#313244;color:#f38ba8;border:1px solid #45475a;border-radius:8px;padding:4px 10px;font-weight:700;font-size:12px;';
                banner.appendChild(msg);
                banner.appendChild(cancelBtn);
                (document.body || document.documentElement).appendChild(banner);

                function cleanup() {
                    window.__archyPickerActive = false;
                    if (lastEl) lastEl.style.outline = prevOutline;
                    banner.remove();
                    document.removeEventListener('mousemove', onMove, true);
                    document.removeEventListener('click', onClick, true);
                    document.removeEventListener('keydown', onKey, true);
                }

                cancelBtn.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    cleanup();
                }, true);

                function onMove(e) {
                    if (banner.contains(e.target)) return;
                    if (lastEl && lastEl !== e.target) {
                        lastEl.style.outline = prevOutline;
                    }
                    lastEl = e.target;
                    prevOutline = lastEl.style.outline || '';
                    lastEl.style.outline = '2px solid #f38ba8';
                }

                function onClick(e) {
                    if (banner.contains(e.target)) return;
                    e.preventDefault();
                    e.stopPropagation();
                    const target = e.target;
                    if (target && target !== document.body && target !== document.documentElement) {
                        target.style.setProperty('display', 'none', 'important');
                        if (window.ArchyBridge) {
                            window.ArchyBridge.incrementBlocked(1);
                        }
                    }
                    cleanup();
                }

                function onKey(e) {
                    if (e.key === 'Escape') cleanup();
                }

                document.addEventListener('mousemove', onMove, true);
                document.addEventListener('click', onClick, true);
                document.addEventListener('keydown', onKey, true);
            })();
        """.trimIndent()
    }

    private fun quoteJs(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "\\n")
            .replace("\r", "")
        return "'$escaped'"
    }
}
