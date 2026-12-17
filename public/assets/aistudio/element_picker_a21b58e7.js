(function() {
    if (window.__archyPickerActive) return;
    window.__archyPickerActive = true;
    let lastEl = null;
    let prevOutline = '';

    const banner = document.createElement('div');
    banner.textContent = 'Archy Element Blocker: Click any element on the page to block it (Press Esc to cancel)';
    banner.style.cssText = 'position:fixed;top:12px;left:50%;transform:translateX(-50%);background:#1e1e2e;color:#89b4fa;border:2px solid #89b4fa;padding:8px 16px;border-radius:10px;font-family:system-ui,sans-serif;font-weight:bold;font-size:13px;z-index:2147483647;box-shadow:0 6px 16px rgba(0,0,0,0.45);pointer-events:none;';
    document.body.appendChild(banner);

    function cleanup() {
        window.__archyPickerActive = false;
        if (lastEl) lastEl.style.outline = prevOutline;
        banner.remove();
        document.removeEventListener('mousemove', onMove, true);
        document.removeEventListener('click', onClick, true);
        document.removeEventListener('keydown', onKey, true);
    }

    function onMove(e) {
        if (e.target === banner) return;
        if (lastEl && lastEl !== e.target) {
            lastEl.style.outline = prevOutline;
        }
        lastEl = e.target;
        prevOutline = lastEl.style.outline || '';
        lastEl.style.outline = '2px solid #f38ba8';
    }

    function onClick(e) {
        e.preventDefault();
        e.stopPropagation();
        if (lastEl && lastEl !== document.body && lastEl !== document.documentElement) {
            lastEl.style.setProperty('display', 'none', 'important');
            document.title = 'ARCHY_CMD:increment_blocked:1';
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
