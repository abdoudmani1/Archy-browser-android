package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UrlUtils
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.InstalledExtension
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinPeach
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSubtext1
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinSurface1
import com.example.ui.theme.CatppuccinText
import java.util.Locale

@Composable
fun ExtensionsMenuDialog(
    activeTab: BrowserTab,
    settings: BrowserSettings,
    installedExtensions: List<InstalledExtension>,
    extServerPort: Int,
    totalAdsBlocked: Long,
    isSitePaused: Boolean,
    onDismiss: () -> Unit,
    onToggleAdShield: (Boolean) -> Unit,
    onToggleUniversalDarkMode: (Boolean) -> Unit,
    onToggleCookieWallSkip: (Boolean) -> Unit,
    onToggleSiteWhitelist: (String) -> Unit,
    onPickElement: () -> Unit,
    onToggleExtensionEnabled: (String) -> Unit,
    onOpenExtensionOptions: (String) -> Unit,
    onOpenStore: () -> Unit,
    onOpenExtensionsManager: () -> Unit,
    onOpenUrlInNewTab: (String) -> Unit,
    onBridgeCommand: (String) -> Unit,
) {
    var selectedExtId by remember { mutableStateOf<String?>(null) }
    val selectedExt = installedExtensions.firstOrNull { it.id == selectedExtId }
    val currentHost = UrlUtils.extractHost(activeTab.url)
    val hostLabel = currentHost ?: activeTab.url

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = CatppuccinBase,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            when {
                selectedExt == null -> {
                    ExtensionsMainMenuView(
                        hostLabel = hostLabel,
                        settings = settings,
                        installedExtensions = installedExtensions,
                        onDismiss = onDismiss,
                        onSelectExt = { selectedExtId = it.id },
                        onToggleAdShield = { onToggleAdShield(!settings.adShieldEnabled) },
                        onToggleDarkMode = { onToggleUniversalDarkMode(!settings.universalDarkMode) },
                        onOpenStore = {
                            onDismiss()
                            onOpenStore()
                        },
                        onOpenManager = {
                            onDismiss()
                            onOpenExtensionsManager()
                        },
                    )
                }

                isAdblockExtension(selectedExt) -> {
                    AdblockExtensionDetailView(
                        ext = selectedExt,
                        hostLabel = currentHost ?: "New Tab / Internal",
                        canPauseSite = !activeTab.isInternal && !currentHost.isNullOrBlank(),
                        isSitePaused = isSitePaused,
                        adShieldEnabled = settings.adShieldEnabled || selectedExt.enabled,
                        cookieWallSkip = settings.cookieWallSkipEnabled,
                        adsOnPage = activeTab.adsBlockedOnPage,
                        totalAdsBlocked = totalAdsBlocked,
                        onBack = { selectedExtId = null },
                        onToggleCookieWallSkip = { onToggleCookieWallSkip(!settings.cookieWallSkipEnabled) },
                        onPickElement = {
                            onDismiss()
                            onPickElement()
                        },
                        onToggleSitePause = {
                            if (!currentHost.isNullOrBlank()) {
                                onToggleSiteWhitelist(currentHost)
                            }
                        },
                        onToggleEnabled = { onToggleExtensionEnabled(selectedExt.id) },
                        onOpenOptions = if (selectedExt.optionsRelPath != null) {
                            { onOpenExtensionOptions(selectedExt.id) }
                        } else {
                            null
                        },
                    )
                }

                !selectedExt.popupRelPath.isNullOrBlank() && extServerPort > 0 -> {
                    ExtensionPopupFrameView(
                        ext = selectedExt,
                        popupUrl = "http://127.0.0.1:$extServerPort/ext/${Uri.encode(selectedExt.id)}/${selectedExt.popupRelPath}",
                        activeTabUrl = activeTab.url,
                        onBack = { selectedExtId = null },
                        onToggleEnabled = { onToggleExtensionEnabled(selectedExt.id) },
                        onOpenOptions = if (selectedExt.optionsRelPath != null) {
                            { onOpenExtensionOptions(selectedExt.id) }
                        } else {
                            null
                        },
                        onOpenUrlInNewTab = { url ->
                            onDismiss()
                            onOpenUrlInNewTab(url)
                        },
                        onBridgeCommand = onBridgeCommand,
                    )
                }

                else -> {
                    GenericExtensionDetailView(
                        ext = selectedExt,
                        onBack = { selectedExtId = null },
                        onToggleEnabled = { onToggleExtensionEnabled(selectedExt.id) },
                        onOpenOptions = if (selectedExt.optionsRelPath != null) {
                            { onOpenExtensionOptions(selectedExt.id) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionsMainMenuView(
    hostLabel: String,
    settings: BrowserSettings,
    installedExtensions: List<InstalledExtension>,
    onDismiss: () -> Unit,
    onSelectExt: (InstalledExtension) -> Unit,
    onToggleAdShield: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenManager: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Extensions",
                    style = MaterialTheme.typography.titleLarge,
                    color = CatppuccinText,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = hostLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = CatppuccinBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("extensions_dialog_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = CatppuccinSubtext0,
                )
            }
        }

        HorizontalDivider(color = CatppuccinSurface0)

        Text(
            text = "INSTALLED EXTENSIONS (TAP TO OPEN)",
            style = MaterialTheme.typography.labelSmall,
            color = CatppuccinSubtext0,
            fontWeight = FontWeight.Bold,
        )

        if (installedExtensions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CatppuccinMantle,
                border = BorderStroke(1.dp, CatppuccinSurface0),
            ) {
                Text(
                    text = "No extensions installed yet. Tap Open Archy Add-on Store below to install Firefox extensions (.xpi).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CatppuccinSubtext0,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            installedExtensions.forEach { ext ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectExt(ext) }
                        .testTag("ext_menu_item_${ext.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = CatppuccinMantle,
                    border = BorderStroke(1.dp, CatppuccinSurface0),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExtensionDataUriIcon(
                            iconDataUri = ext.iconDataUri,
                            id = ext.id,
                            kind = ext.kind,
                            size = 34.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ext.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = CatppuccinText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (ext.enabled) "Active · ${ext.kind}" else "Disabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ext.enabled) CatppuccinGreen else CatppuccinRed,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = CatppuccinBlue,
                        )
                    }
                }
            }
        }

        Text(
            text = "BUILT-IN PROTECTIONS",
            style = MaterialTheme.typography.labelSmall,
            color = CatppuccinSubtext0,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp),
        )

        BuiltinToggleRow(
            title = "Archy Ad-Shield",
            pillLabel = if (settings.adShieldEnabled) "Enabled" else "Disabled",
            active = settings.adShieldEnabled,
            activeIsDangerOff = true,
            testTag = "ext_menu_toggle_adshield",
            onClick = onToggleAdShield,
        )

        BuiltinToggleRow(
            title = "Universal Dark Mode",
            pillLabel = if (settings.universalDarkMode) "ON" else "OFF",
            active = settings.universalDarkMode,
            activeIsDangerOff = false,
            testTag = "ext_menu_toggle_darkmode",
            onClick = onToggleDarkMode,
        )

        HorizontalDivider(color = CatppuccinSurface0)

        Button(
            onClick = onOpenStore,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CatppuccinBlue,
                contentColor = CatppuccinCrust,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("ext_menu_open_store_button"),
        ) {
            Text("Open Archy Add-on Store", fontWeight = FontWeight.Bold)
        }

        FilledTonalButton(
            onClick = onOpenManager,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = CatppuccinSurface0,
                contentColor = CatppuccinText,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("ext_menu_manage_button"),
        ) {
            Text("Manage All Extensions", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BuiltinToggleRow(
    title: String,
    pillLabel: String,
    active: Boolean,
    activeIsDangerOff: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = CatppuccinMantle,
        border = BorderStroke(1.dp, CatppuccinSurface0),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = CatppuccinText,
                fontWeight = FontWeight.Medium,
            )
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClick)
                    .testTag(testTag),
                shape = RoundedCornerShape(10.dp),
                color = when {
                    active -> CatppuccinGreen
                    activeIsDangerOff -> CatppuccinRed
                    else -> CatppuccinSurface0
                },
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active || activeIsDangerOff) CatppuccinCrust else CatppuccinSubtext0,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdblockExtensionDetailView(
    ext: InstalledExtension,
    hostLabel: String,
    canPauseSite: Boolean,
    isSitePaused: Boolean,
    adShieldEnabled: Boolean,
    cookieWallSkip: Boolean,
    adsOnPage: Int,
    totalAdsBlocked: Long,
    onBack: () -> Unit,
    onToggleCookieWallSkip: () -> Unit,
    onPickElement: () -> Unit,
    onToggleSitePause: () -> Unit,
    onToggleEnabled: () -> Unit,
    onOpenOptions: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DetailTopBar(
            ext = ext,
            trailingText = "v${ext.version}",
            onBack = onBack,
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CatppuccinMantle,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = hostLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = CatppuccinText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val (bg, fg, txt) = when {
                    !adShieldEnabled -> Triple(CatppuccinRed.copy(alpha = 0.2f), CatppuccinRed, "Disabled")
                    isSitePaused -> Triple(CatppuccinPeach.copy(alpha = 0.2f), CatppuccinPeach, "Paused on this site")
                    else -> Triple(CatppuccinGreen.copy(alpha = 0.2f), CatppuccinGreen, "Protected")
                }
                Surface(shape = RoundedCornerShape(12.dp), color = bg) {
                    Text(
                        text = txt,
                        color = fg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CatppuccinMantle,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Block Ads & Trackers",
                    style = MaterialTheme.typography.labelLarge,
                    color = CatppuccinSubtext0,
                )
                HorizontalDivider(color = CatppuccinSurface0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = adsOnPage.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CatppuccinRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "on this page",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatppuccinSubtext0,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = totalAdsBlocked.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CatppuccinRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "in total",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatppuccinSubtext0,
                        )
                    }
                }
            }
        }

        BuiltinToggleRow(
            title = "Skip Cookie Walls & Popups",
            pillLabel = if (cookieWallSkip) "ON" else "OFF",
            active = cookieWallSkip,
            activeIsDangerOff = false,
            testTag = "ext_adblock_cookie_toggle",
            onClick = onToggleCookieWallSkip,
        )

        Surface(
            shape = RoundedCornerShape(11.dp),
            color = CatppuccinMantle,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Block Distraction / Element",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatppuccinText,
                    fontWeight = FontWeight.Medium,
                )
                Button(
                    onClick = onPickElement,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CatppuccinBlue,
                        contentColor = CatppuccinCrust,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Pick on Page", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (canPauseSite) {
            Button(
                onClick = onToggleSitePause,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSitePaused) CatppuccinGreen else CatppuccinSurface0,
                    contentColor = if (isSitePaused) CatppuccinCrust else CatppuccinText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = if (isSitePaused) "Resume on this site" else "Pause on this site",
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (onOpenOptions != null) {
            FilledTonalButton(
                onClick = onOpenOptions,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CatppuccinSurface0,
                    contentColor = CatppuccinBlue,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text("Open Dashboard / Settings", fontWeight = FontWeight.Bold)
            }
        }

        FilledTonalButton(
            onClick = onToggleEnabled,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (ext.enabled) CatppuccinSurface0 else CatppuccinGreen,
                contentColor = if (ext.enabled) CatppuccinRed else CatppuccinCrust,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                text = if (ext.enabled) "Disable Extension" else "Enable Extension",
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ExtensionPopupFrameView(
    ext: InstalledExtension,
    popupUrl: String,
    activeTabUrl: String,
    onBack: () -> Unit,
    onToggleEnabled: () -> Unit,
    onOpenOptions: (() -> Unit)?,
    onOpenUrlInNewTab: (String) -> Unit,
    onBridgeCommand: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CatppuccinMantle)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "All Extensions",
                    tint = CatppuccinText,
                )
            }
            ExtensionDataUriIcon(
                iconDataUri = ext.iconDataUri,
                id = ext.id,
                kind = ext.kind,
                size = 24.dp,
            )
            Text(
                text = ext.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = CatppuccinText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onOpenOptions != null) {
                IconButton(onClick = onOpenOptions) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Extension Options",
                        tint = CatppuccinBlue,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleEnabled),
                shape = RoundedCornerShape(10.dp),
                color = if (ext.enabled) CatppuccinGreen.copy(alpha = 0.2f) else CatppuccinRed.copy(alpha = 0.2f),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (ext.enabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ext.enabled) CatppuccinGreen else CatppuccinRed,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        HorizontalDivider(color = CatppuccinSurface0)

        key(ext.id, popupUrl) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 430.dp)
                    .height(340.dp),
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(AndroidColor.parseColor("#181825"))
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            allowFileAccess = false
                            allowContentAccess = false
                        }
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun handleCommand(cmd: String) {
                                    onBridgeCommand(cmd)
                                }
                            },
                            "ArchyBridge",
                        )
                        webChromeClient = object : WebChromeClient() {
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank() && title.startsWith("ARCHY_CMD:")) {
                                    onBridgeCommand(title)
                                }
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val target = request?.url?.toString() ?: return false
                                val host = request.url?.host
                                if (host == "127.0.0.1" || host == "localhost") {
                                    return false
                                }
                                if (target.startsWith("http://") || target.startsWith("https://")) {
                                    onOpenUrlInNewTab(target)
                                    return true
                                }
                                return true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                val safeTabUrl = activeTabUrl.replace("\\", "\\\\").replace("'", "\\'")
                                val injectDarkPopupCss = """
                                    (function(){
                                        window.__archyActiveTabUrl = '$safeTabUrl';
                                        if (document.getElementById('archy-popup-dark')) return;
                                        var st = document.createElement('style');
                                        st.id = 'archy-popup-dark';
                                        st.textContent = `
                                            html, body { background-color: #181825 !important; color: #cdd6f4 !important; margin: 0 !important; padding: 6px !important; font-family: system-ui, -apple-system, sans-serif !important; }
                                            ul, ol, nav, section, header, footer, div, li { background-color: transparent !important; color: #cdd6f4 !important; border-color: #313244 !important; }
                                            li:hover, button:hover, a:hover, [role="menuitem"]:hover { background-color: #313244 !important; }
                                        `;
                                        (document.head || document.documentElement).appendChild(st);
                                    })();
                                """.trimIndent()
                                view?.evaluateJavascript(injectDarkPopupCss, null)
                            }
                        }
                        loadUrl(popupUrl)
                    }
                },
            )
        }
    }
}

@Composable
private fun GenericExtensionDetailView(
    ext: InstalledExtension,
    onBack: () -> Unit,
    onToggleEnabled: () -> Unit,
    onOpenOptions: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailTopBar(
            ext = ext,
            trailingText = "v${ext.version}",
            onBack = onBack,
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CatppuccinMantle,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (ext.enabled) CatppuccinGreen.copy(alpha = 0.2f) else CatppuccinRed.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = if (ext.enabled) "Active" else "Disabled",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ext.enabled) CatppuccinGreen else CatppuccinRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = ext.kind,
                    style = MaterialTheme.typography.labelMedium,
                    color = CatppuccinOverlay0,
                )
                Text(
                    text = ext.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatppuccinSubtext1,
                )
            }
        }

        if (onOpenOptions != null) {
            Button(
                onClick = onOpenOptions,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CatppuccinBlue,
                    contentColor = CatppuccinCrust,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text("Open Extension Options", fontWeight = FontWeight.Bold)
            }
        }

        FilledTonalButton(
            onClick = onToggleEnabled,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (ext.enabled) CatppuccinSurface0 else CatppuccinGreen,
                contentColor = if (ext.enabled) CatppuccinRed else CatppuccinCrust,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                text = if (ext.enabled) "Disable Extension" else "Enable Extension",
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DetailTopBar(
    ext: InstalledExtension,
    trailingText: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "All Extensions",
                tint = CatppuccinText,
            )
        }
        ExtensionDataUriIcon(
            iconDataUri = ext.iconDataUri,
            id = ext.id,
            kind = ext.kind,
            size = 26.dp,
        )
        Text(
            text = ext.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = CatppuccinText,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CatppuccinMantle,
            border = BorderStroke(1.dp, CatppuccinSurface0),
        ) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = CatppuccinSubtext0,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
    HorizontalDivider(color = CatppuccinSurface0)
}

private fun isAdblockExtension(ext: InstalledExtension): Boolean {
    val idLower = ext.id.lowercase(Locale.US)
    val nameLower = ext.displayName.lowercase(Locale.US)
    return idLower.contains("ublock") ||
        idLower.contains("adblock") ||
        idLower.contains("adguard") ||
        nameLower.contains("ublock") ||
        nameLower.contains("adblock")
}
