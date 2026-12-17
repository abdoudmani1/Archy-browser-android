package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayDisabled
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BrowserSettings
import com.example.model.ExtremeBareMinPresets
import com.example.model.ExtremeRamCapPresets
import com.example.model.MemoryProfile
import com.example.model.PageZoomPresets
import com.example.model.RamTelemetry
import com.example.model.SearchEngine
import com.example.model.UserAgentMode
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSky
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinSurface1
import com.example.ui.theme.CatppuccinText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    telemetry: RamTelemetry,
    onSelectMemoryProfile: (MemoryProfile) -> Unit,
    onSelectExtremeCapMb: (Int) -> Unit,
    onSelectBareMinTabMb: (Int) -> Unit,
    onFlushRamCache: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSelectPageZoom: (Int) -> Unit,
    onSelectUserAgentMode: (UserAgentMode) -> Unit,
    onToggleAdShield: (Boolean) -> Unit,
    onToggleCookieWallSkip: (Boolean) -> Unit,
    onToggleUniversalDarkMode: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit,
    onToggleBlockAutoplay: (Boolean) -> Unit,
    onToggleJavaScript: (Boolean) -> Unit,
    onWipeCookies: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveAvgPerTab = telemetry.appPssMb / telemetry.tabCount.coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatppuccinCrust),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CatppuccinText,
                )
                Text(
                    text = "archy://settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = CatppuccinSubtext0,
                )
            }

            // Live Auto-Refreshing RAM Telemetry Card (1.5s)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatppuccinBase,
                border = BorderStroke(1.dp, CatppuccinSurface0),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = CatppuccinBlue,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Live RAM Telemetry",
                                style = MaterialTheme.typography.titleMedium,
                                color = CatppuccinText,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CatppuccinGreen.copy(alpha = 0.14f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CatppuccinGreen),
                                )
                                Text(
                                    text = "LIVE · 1.5s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CatppuccinGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryCell(
                            label = "App PSS",
                            value = "${telemetry.appPssMb} MB",
                            accent = CatppuccinBlue,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryCell(
                            label = "Live Avg/Tab",
                            value = "$liveAvgPerTab MB",
                            accent = CatppuccinSky,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryCell(
                            label = "Tab Budget",
                            value = "${telemetry.perTabBudgetMb} MB",
                            accent = if (telemetry.perTabBudgetMb >= settings.bareMinTabMb) {
                                CatppuccinGreen
                            } else {
                                CatppuccinRed
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val appRatio = (telemetry.appPssMb.toFloat() / telemetry.effectiveCapMb.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "App Memory vs Cap",
                                style = MaterialTheme.typography.bodySmall,
                                color = CatppuccinSubtext0,
                            )
                            Text(
                                text = "${telemetry.appPssMb} / ${telemetry.effectiveCapMb} MB",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (appRatio >= 0.90f) CatppuccinRed else CatppuccinText,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { appRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (appRatio >= 0.90f) CatppuccinRed else CatppuccinBlue,
                            trackColor = CatppuccinCrust,
                        )
                    }

                    val sysRatio = (telemetry.systemUsedMb.toFloat() / telemetry.systemTotalMb.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "System RAM (${telemetry.systemAvailMb} MB free)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CatppuccinSubtext0,
                            )
                            Text(
                                text = "${telemetry.systemUsedMb} / ${telemetry.systemTotalMb} MB",
                                style = MaterialTheme.typography.labelMedium,
                                color = CatppuccinText,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { sysRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CatppuccinGreen,
                            trackColor = CatppuccinCrust,
                        )
                    }

                    FilledTonalButton(
                        onClick = onFlushRamCache,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinBlue,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("flush_ram_cache_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Flush RAM Cache Now",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Memory Profile & 4GB Extreme Tuning Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatppuccinBase,
                border = BorderStroke(1.dp, CatppuccinSurface0),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Memory Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = CatppuccinText,
                    )

                    MemoryProfile.entries.forEach { profile ->
                        val selected = settings.memoryProfile == profile
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMemoryProfile(profile) }
                                .testTag("profile_${profile.name}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CatppuccinBlue.copy(alpha = 0.14f) else CatppuccinMantle,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CatppuccinBlue else CatppuccinSurface0,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) CatppuccinBlue else CatppuccinText,
                                    )
                                    Text(
                                        text = profile.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatppuccinSubtext0,
                                    )
                                }
                                if (selected) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CatppuccinBlue,
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CatppuccinCrust,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CatppuccinSurface0, modifier = Modifier.padding(vertical = 2.dp))

                    val isExtreme = settings.memoryProfile == MemoryProfile.EXTREME_4GB
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "4GB Extreme RAM Cap",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isExtreme) CatppuccinText else CatppuccinSubtext0,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExtremeRamCapPresets.forEach { preset ->
                                val isSelected = settings.extremeRamCapMb == preset.capMb
                                PresetChip(
                                    label = preset.label,
                                    selected = isSelected,
                                    emphasized = isExtreme,
                                    testTag = "ram_cap_${preset.capMb}",
                                    onClick = { onSelectExtremeCapMb(preset.capMb) },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "4GB Bare Minimum per Tab",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isExtreme) CatppuccinText else CatppuccinSubtext0,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExtremeBareMinPresets.forEach { minMb ->
                                PresetChip(
                                    label = "$minMb MB",
                                    selected = settings.bareMinTabMb == minMb,
                                    emphasized = isExtreme,
                                    testTag = "bare_min_$minMb",
                                    onClick = { onSelectBareMinTabMb(minMb) },
                                )
                            }
                        }
                    }
                }
            }

            // Search Engine, Page Zoom & User-Agent Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatppuccinBase,
                border = BorderStroke(1.dp, CatppuccinSurface0),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SectionHeader(icon = Icons.Rounded.Search, title = "Search Engine")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchEngine.entries.forEach { engine ->
                            PresetChip(
                                label = engine.displayName,
                                selected = settings.searchEngine == engine,
                                emphasized = true,
                                testTag = "search_engine_${engine.name}",
                                onClick = { onSelectSearchEngine(engine) },
                            )
                        }
                    }

                    HorizontalDivider(color = CatppuccinSurface0)

                    SectionHeader(icon = Icons.Rounded.ZoomIn, title = "Default Page Zoom")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PageZoomPresets.forEach { zoom ->
                            PresetChip(
                                label = "$zoom%",
                                selected = settings.pageZoomPercent == zoom,
                                emphasized = true,
                                testTag = "page_zoom_$zoom",
                                onClick = { onSelectPageZoom(zoom) },
                            )
                        }
                    }

                    HorizontalDivider(color = CatppuccinSurface0)

                    SectionHeader(icon = Icons.Rounded.Public, title = "Browser User-Agent")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UserAgentMode.entries.forEach { mode ->
                            PresetChip(
                                label = mode.displayName,
                                selected = settings.userAgentMode == mode,
                                emphasized = true,
                                testTag = "user_agent_${mode.name}",
                                onClick = { onSelectUserAgentMode(mode) },
                            )
                        }
                    }
                }
            }

            // Shield, Privacy & Rendering Toggles
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatppuccinBase,
                border = BorderStroke(1.dp, CatppuccinSurface0),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Shield, Privacy & Rendering",
                        style = MaterialTheme.typography.titleMedium,
                        color = CatppuccinText,
                    )

                    SettingsToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "Ad-Shield",
                        subtitle = "Block ad networks, trackers, & YouTube ads",
                        checked = settings.adShieldEnabled,
                        onCheckedChange = onToggleAdShield,
                        testTag = "settings_ad_shield_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.Cookie,
                        title = "Cookie Wall Skipping",
                        subtitle = "Hide cookie consent banners & unlock scroll",
                        checked = settings.cookieWallSkipEnabled,
                        onCheckedChange = onToggleCookieWallSkip,
                        testTag = "settings_cookie_skip_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Universal Dark Mode",
                        subtitle = "Force dark palette on light web pages",
                        checked = settings.universalDarkMode,
                        onCheckedChange = onToggleUniversalDarkMode,
                        testTag = "settings_dark_mode_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.DesktopWindows,
                        title = "Desktop Mode",
                        subtitle = "Request desktop sites by default",
                        checked = settings.desktopMode,
                        onCheckedChange = onToggleDesktopMode,
                        testTag = "settings_desktop_mode_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.Block,
                        title = "Block Third-Party Cookies",
                        subtitle = "Isolate cross-site tracking cookies",
                        checked = settings.blockThirdPartyCookies,
                        onCheckedChange = onToggleBlockThirdPartyCookies,
                        testTag = "settings_third_party_cookies_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.PlayDisabled,
                        title = "Block Media Autoplay",
                        subtitle = "Require tap gesture before media playback",
                        checked = settings.blockAutoplay,
                        onCheckedChange = onToggleBlockAutoplay,
                        testTag = "settings_block_autoplay_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    SettingsToggleRow(
                        icon = Icons.Rounded.Code,
                        title = "JavaScript Enabled",
                        subtitle = "Disable for maximum hardening & speed",
                        checked = settings.javaScriptEnabled,
                        onCheckedChange = onToggleJavaScript,
                        testTag = "settings_javascript_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onWipeCookies,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinRed.copy(alpha = 0.16f),
                                contentColor = CatppuccinRed,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wipe_cookies_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Wipe Cookies", fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = onOpenDownloads,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinSurface0,
                                contentColor = CatppuccinSky,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_open_downloads_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Downloads", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenExtensions,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinSurface0,
                                contentColor = CatppuccinBlue,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_open_extensions_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Extensions", fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = onOpenStore,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinSurface0,
                                contentColor = CatppuccinGreen,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_open_store_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Add-on Store", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CatppuccinBlue,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CatppuccinText,
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    emphasized: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected && emphasized -> CatppuccinBlue
            selected -> CatppuccinSurface0
            else -> CatppuccinMantle
        },
        border = BorderStroke(
            1.dp,
            if (selected) CatppuccinBlue else CatppuccinSurface0,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected && emphasized) CatppuccinCrust else CatppuccinText,
            )
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CatppuccinCrust,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = CatppuccinSubtext0,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) CatppuccinGreen else CatppuccinOverlay0,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CatppuccinText,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CatppuccinSubtext0,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = CatppuccinCrust,
                checkedTrackColor = CatppuccinGreen,
                uncheckedThumbColor = CatppuccinSubtext0,
                uncheckedTrackColor = CatppuccinSurface0,
                uncheckedBorderColor = CatppuccinSurface1,
            ),
        )
    }
}
