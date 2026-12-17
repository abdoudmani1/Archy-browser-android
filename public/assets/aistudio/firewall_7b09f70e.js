(function() {
    if (window.__archyFirewallInstalled) return;
    window.__archyFirewallInstalled = true;

    const wl = window.__archyWhitelistedHosts || [];
    const currentHost = (location.hostname || '').replace(/^www\./, '').toLowerCase();
    if (currentHost && wl.includes(currentHost)) return;

    const DEFAULT_DOMAINS = [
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
        " upload.luckyorange.net", "cs.luckyorange.net", "settings.luckyorange.net",
        "stats.wp.com", "bugsnag.com", "notify.bugsnag.com", "sessions.bugsnag.com", "api.bugsnag.com",
        "sentry-cdn.com", "getsentry.com", "browser.sentry-cdn.com", "app.getsentry.com",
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
        "quantserve.com", "pixel.quantserve.com", "outbrain.com", "widgets.outbrain.com",
        "taboola.com", "cdn.taboola.com", "trc.taboola.com", "criteo.com", "criteo.net",
        "static.criteo.net", "gum.criteo.com", "rubiconproject.com", "fastlane.rubiconproject.com",
        "pubmatic.com", "ads.pubmatic.com", "openx.net", "adnxs.com", "ib.adnxs.com",
        "moatads.com", "z.moatads.com", "smartadserver.com", "popads.net", "popcash.net",
        "propellerads.com", "exoclick.com", "mgid.com", "revcontent.com", "teads.tv",
        "clarity.ms", "mixpanel.com", "api.mixpanel.com", "amplitude.com", "api.amplitude.com",
        "segment.io", "segment.com", "cdn.segment.com", "api.segment.io", "appsflyer.com",
        "adjust.com", "app.adjust.com", "branch.io", "api.branch.io", "onesignal.com"
    ];

    const BLOCKED_SET = new Set(DEFAULT_DOMAINS);
    const extraDomains = window.__archyExtraBlockedDomains || [];
    for (let i = 0; i < extraDomains.length; i++) {
        BLOCKED_SET.add(extraDomains[i]);
    }

    const BLOCKED_PATH_PATTERNS = [
        "/pagead.js", "/pagead/", "/ads.js", "/adframe.js", "/adserver",
        "/advert.js", "/advertising.js", "/prebid.js", "/show_ads.js",
        "/adsbygoogle.js", "/gpt.js", "/analytics.js", "/gtm.js",
        "/fbevents.js", "/bat.js", "/quant.js", "/uel/ad"
    ];

    try {
        if (!window.adsbygoogle) window.adsbygoogle = { loaded: true, push: function() {} };
        if (!window.googletag) window.googletag = { cmd: [], apiReady: true, pubads: function() { return { enableSingleRequest: function(){}, setTargeting: function(){}, refresh: function(){} }; }, enableServices: function(){} };
    } catch(e) {}

    let pendingCount = 0;
    let flushTimer = null;
    function recordBlocked() {
        pendingCount++;
        if (!flushTimer) {
            flushTimer = setTimeout(function() {
                const c = pendingCount;
                pendingCount = 0;
                flushTimer = null;
                try {
                    const prev = document.title || '';
                    document.title = 'ARCHY_CMD:increment_blocked:' + c;
                    setTimeout(function() {
                        if (document.title.startsWith('ARCHY_CMD:')) {
                            document.title = prev;
                        }
                    }, 15);
                } catch(e) {}
            }, 600);
        }
    }

    const SAFE_CORE_HOSTS = new Set([
        "youtube.com", "m.youtube.com", "music.youtube.com",
        "ytimg.com", "s.ytimg.com", "i.ytimg.com", "googlevideo.com", "youtube-nocookie.com",
        "google.com", "accounts.google.com", "apis.google.com",
        "gstatic.com", "fonts.gstatic.com", "googleapis.com", "fonts.googleapis.com",
        "googleusercontent.com", "ggpht.com", "github.com", "addons.mozilla.org"
    ]);

    function isHostBlocked(host) {
        if (!host) return false;
        let h = host.toLowerCase().replace(/^www\./, '');
        if (h === currentHost && currentHost !== '') return false;
        if (SAFE_CORE_HOSTS.has(h)) return false;
        while (true) {
            if (BLOCKED_SET.has(h)) return true;
            const dot = h.indexOf('.');
            if (dot === -1) break;
            h = h.substring(dot + 1);
        }
        return false;
    }

    function isUrlBlocked(rawUrl) {
        if (!rawUrl) return false;
        if (typeof rawUrl !== 'string') {
            if (rawUrl.url) rawUrl = String(rawUrl.url);
            else if (rawUrl.href) rawUrl = String(rawUrl.href);
            else rawUrl = String(rawUrl);
        }
        const trimmed = rawUrl.trim();
        if (!trimmed || trimmed.startsWith('data:') || trimmed.startsWith('blob:') || trimmed.startsWith('archy:') || trimmed.startsWith('javascript:')) {
            return false;
        }
        try {
            const base = (location.href && location.href.startsWith('http')) ? location.href : 'https://example.com/';
            const parsed = new URL(trimmed, base);
            const h = (parsed.hostname || '').toLowerCase();
            const p = (parsed.pathname || '').toLowerCase();

            if (isHostBlocked(h)) return true;
            for (let i = 0; i < BLOCKED_PATH_PATTERNS.length; i++) {
                if (p.indexOf(BLOCKED_PATH_PATTERNS[i]) !== -1) return true;
            }
        } catch(e) {
            const lower = trimmed.toLowerCase();
            const m = lower.match(/^(?:https?:)?\/\/([^\/:?#]+)/);
            if (m && m[1] && isHostBlocked(m[1])) return true;
            for (let i = 0; i < BLOCKED_PATH_PATTERNS.length; i++) {
                if (lower.indexOf(BLOCKED_PATH_PATTERNS[i]) !== -1) return true;
            }
        }
        return false;
    }

    const origFetch = window.fetch;
    if (origFetch) {
        window.fetch = function(input, init) {
            let url = '';
            try {
                if (typeof input === 'string') url = input;
                else if (input && typeof input.url === 'string') url = input.url;
                else if (input && input.href) url = String(input.href);
            } catch(e) {}
            if (isUrlBlocked(url)) {
                recordBlocked();
                return Promise.reject(new TypeError('Failed to fetch'));
            }
            return origFetch.apply(this, arguments);
        };
    }

    const origOpen = XMLHttpRequest.prototype.open;
    const origSend = XMLHttpRequest.prototype.send;
    XMLHttpRequest.prototype.open = function(method, url) {
        this.__archyBlocked = isUrlBlocked(url);
        if (this.__archyBlocked) recordBlocked();
        return origOpen.apply(this, arguments);
    };
    XMLHttpRequest.prototype.send = function() {
        if (this.__archyBlocked) {
            const self = this;
            setTimeout(function() {
                try {
                    self.dispatchEvent(new Event('error'));
                } catch(e) {}
            }, 0);
            return;
        }
        return origSend.apply(this, arguments);
    };

    if (navigator && navigator.sendBeacon) {
        const origBeacon = navigator.sendBeacon;
        navigator.sendBeacon = function(url, data) {
            if (isUrlBlocked(url)) {
                recordBlocked();
                return false;
            }
            return origBeacon.apply(this, arguments);
        };
    }

    function hookUrlProperty(Proto, prop) {
        if (!Proto) return;
        const desc = Object.getOwnPropertyDescriptor(Proto, prop);
        if (desc && desc.set) {
            Object.defineProperty(Proto, prop, {
                get: desc.get,
                set: function(val) {
                    if (isUrlBlocked(val)) {
                        recordBlocked();
                        const self = this;
                        setTimeout(function() {
                            try { self.dispatchEvent(new Event('error')); } catch(e) {}
                        }, 0);
                        return;
                    }
                    return desc.set.call(this, val);
                },
                configurable: true,
                enumerable: true
            });
        }
    }
    hookUrlProperty(window.HTMLScriptElement && HTMLScriptElement.prototype, 'src');
    hookUrlProperty(window.HTMLImageElement && HTMLImageElement.prototype, 'src');
    hookUrlProperty(window.HTMLIFrameElement && HTMLIFrameElement.prototype, 'src');
    hookUrlProperty(window.HTMLEmbedElement && HTMLEmbedElement.prototype, 'src');
    hookUrlProperty(window.HTMLSourceElement && HTMLSourceElement.prototype, 'src');
    hookUrlProperty(window.HTMLLinkElement && HTMLLinkElement.prototype, 'href');

    const origSetAttr = Element.prototype.setAttribute;
    Element.prototype.setAttribute = function(name, value) {
        const n = String(name || '').toLowerCase();
        if ((n === 'src' || n === 'href') && isUrlBlocked(value)) {
            recordBlocked();
            const self = this;
            setTimeout(function() {
                try { self.dispatchEvent(new Event('error')); } catch(e) {}
            }, 0);
            return;
        }
        return origSetAttr.apply(this, arguments);
    };

    function shouldBlockNode(node) {
        if (!node || node.nodeType !== 1) return false;
        const tag = (node.tagName || '').toUpperCase();
        if (tag === 'SCRIPT' || tag === 'IMG' || tag === 'IFRAME' || tag === 'EMBED' || tag === 'SOURCE') {
            const src = node.getAttribute('src') || node.src || '';
            if (isUrlBlocked(src)) return true;
        } else if (tag === 'LINK') {
            const href = node.getAttribute('href') || node.href || '';
            if (isUrlBlocked(href)) return true;
        }
        return false;
    }

    const origAppend = Node.prototype.appendChild;
    Node.prototype.appendChild = function(child) {
        if (shouldBlockNode(child)) {
            recordBlocked();
            setTimeout(function() {
                try { child.dispatchEvent(new Event('error')); } catch(e) {}
            }, 0);
            return child;
        }
        return origAppend.apply(this, arguments);
    };

    const origInsertBefore = Node.prototype.insertBefore;
    Node.prototype.insertBefore = function(newNode, refNode) {
        if (shouldBlockNode(newNode)) {
            recordBlocked();
            setTimeout(function() {
                try { newNode.dispatchEvent(new Event('error')); } catch(e) {}
            }, 0);
            return newNode;
        }
        return origInsertBefore.apply(this, arguments);
    };

    const obs = new MutationObserver(function(mutations) {
        for (let i = 0; i < mutations.length; i++) {
            const added = mutations[i].addedNodes;
            for (let j = 0; j < added.length; j++) {
                const n = added[j];
                if (shouldBlockNode(n)) {
                    recordBlocked();
                    try {
                        n.removeAttribute('src');
                        n.removeAttribute('href');
                        n.remove();
                    } catch(e) {}
                }
            }
        }
    });
    obs.observe(document.documentElement || document, { childList: true, subtree: true });
})();
