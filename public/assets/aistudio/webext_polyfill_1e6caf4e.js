(function() {
    const extPort = window.__archyExtServerPort || 0;
    const extBase = extPort ? ('http://127.0.0.1:' + extPort) : '';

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
            const bg = getComputedStyle(document.body).backgroundColor;
            if (!bg || bg === 'rgba(0, 0, 0, 0)' || bg === 'transparent' || bg === 'rgb(255, 255, 255)') {
                document.documentElement.style.backgroundColor = '#181825';
                document.body.style.backgroundColor = '#181825';
                document.body.style.color = '#cdd6f4';
            }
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

                const actionStr = JSON.stringify(msg || {}).toLowerCase();
                const sendPopCmd = function(cmd) {
                    try {
                        if (window.top && window.top !== window) {
                            window.top.document.title = cmd;
                        } else {
                            document.title = cmd.replace('ARCHY_POP:', 'ARCHY_CMD:');
                        }
                    } catch(e) {}
                };

                if (actionStr.includes('feedback')) {
                    sendPopCmd('ARCHY_POP:open_new_tab:https://addons.mozilla.org/firefox/addon/easyscreenshot/');
                } else if (actionStr.includes('select') || actionStr.includes('region')) {
                    sendPopCmd('ARCHY_POP:capture_screenshot:region');
                } else if (actionStr.includes('entire') || actionStr.includes('whole') || actionStr.includes('full')) {
                    sendPopCmd('ARCHY_POP:capture_screenshot:full');
                } else if (actionStr.includes('visible') || actionStr.includes('capture') || actionStr.includes('shot')) {
                    sendPopCmd('ARCHY_POP:capture_screenshot:visible');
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
                    try {
                        if (window.top && window.top !== window) {
                            window.top.document.title = 'ARCHY_POP:open_options:' + extId;
                        } else {
                            document.title = 'ARCHY_CMD:nav_ext_options:' + extId;
                        }
                    } catch(e) {}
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
                const activeUrl = window.__archyActiveTabUrl || location.href || 'https://www.youtube.com/';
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
                document.title = 'ARCHY_CMD:open_new_tab:' + u;
                const tab = { id: 2, url: u, active: true };
                if (typeof cb === 'function') setTimeout(() => cb(tab), 0);
                return Promise.resolve(tab);
            },
            update: function(tabIdOrProps, maybeProps, cb) {
                const props = typeof tabIdOrProps === 'object' ? tabIdOrProps : (maybeProps || {});
                const callback = typeof maybeProps === 'function' ? maybeProps : cb;
                if (props.url) {
                    document.title = 'ARCHY_CMD:navigate_active:' + props.url;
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

    if (location.protocol === 'http:' || location.protocol === 'https:') {
        const openTabFromWeb = function(rawUrl) {
            if (!rawUrl) return;
            try {
                const resolved = new URL(String(rawUrl), location.href).href;
                if (resolved.startsWith('http://') || resolved.startsWith('https://')) {
                    const prev = document.title || '';
                    document.title = 'ARCHY_CMD:open_new_tab:' + resolved;
                    setTimeout(function() {
                        if (document.title.startsWith('ARCHY_CMD:')) {
                            document.title = prev;
                        }
                    }, 20);
                }
            } catch(e) {}
        };

        const origWinOpen = window.open;
        window.open = function(url, target, features) {
            if (url && (!target || target === '_blank' || target === '_new')) {
                openTabFromWeb(url);
                return null;
            }
            return origWinOpen ? origWinOpen.apply(this, arguments) : null;
        };

        document.addEventListener('click', function(e) {
            const a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
            if (!a) return;
            const tgt = (a.getAttribute('target') || '').toLowerCase();
            if (tgt === '_blank' || e.ctrlKey || e.metaKey || e.button === 1) {
                const href = a.href;
                if (href && (href.startsWith('http://') || href.startsWith('https://'))) {
                    e.preventDefault();
                    e.stopPropagation();
                    openTabFromWeb(href);
                }
            }
        }, true);
    }

    window.browser = api;
    window.chrome = api;
})();
