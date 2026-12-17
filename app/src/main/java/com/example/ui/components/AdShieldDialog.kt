package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.UrlUtils
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinPeach
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinSurface1
import com.example.ui.theme.CatppuccinText

@Composable
fun AdShieldDialog(
    activeTab: BrowserTab,
    settings: BrowserSettings,
    totalAdsBlocked: Long,
    isSitePaused: Boolean,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onToggleUniversalDarkMode: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleSiteWhitelist: (String) -> Unit,
    onPickElement: () -> Unit,
    onOpenFindInPage: () -> Unit,
) {
    val host = UrlUtils.extractHost(activeTab.url)
    val domainLabel = host ?: "Internal Archy Page"
    val shieldActive = settings.adShieldEnabled && !isSitePaused

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            color = CatppuccinBase,
            border = BorderStroke(1.dp, CatppuccinSurface0),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CatppuccinCrust),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = when {
                                    !settings.adShieldEnabled -> CatppuccinOverlay0
                                    isSitePaused -> CatppuccinPeach
                                    else -> CatppuccinGreen
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Ad-Shield",
                                style = MaterialTheme.typography.titleMedium,
                                color = CatppuccinText,
                            )
                            Text(
                                text = when {
                                    !settings.adShieldEnabled -> "Disabled globally"
                                    isSitePaused -> "Paused on this site"
                                    else -> "Active & blocking trackers"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    !settings.adShieldEnabled -> CatppuccinOverlay0
                                    isSitePaused -> CatppuccinPeach
                                    else -> CatppuccinGreen
                                },
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_ad_shield_dialog"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Ad-Shield dialog",
                            tint = CatppuccinSubtext0,
                        )
                    }
                }

                // Domain + Counters Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CatppuccinCrust,
                    border = BorderStroke(1.dp, CatppuccinSurface0),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column {
                            Text(
                                text = "CURRENT DOMAIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatppuccinSubtext0,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = domainLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = CatppuccinBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatBox(
                                label = "This Page",
                                value = activeTab.adsBlockedOnPage.toString(),
                                accent = CatppuccinRed,
                                modifier = Modifier.weight(1f),
                            )
                            StatBox(
                                label = "Total Blocked",
                                value = totalAdsBlocked.toString(),
                                accent = if (shieldActive) CatppuccinGreen else CatppuccinBlue,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Toggles
                ShieldToggleRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "Universal Dark Mode",
                    subtitle = "Apply Catppuccin contrast to bright pages",
                    checked = settings.universalDarkMode,
                    onCheckedChange = onToggleUniversalDarkMode,
                    testTag = "dialog_dark_mode_switch",
                )

                ShieldToggleRow(
                    icon = Icons.Rounded.DesktopWindows,
                    title = "Desktop Site Mode",
                    subtitle = "Request desktop layout & user-agent",
                    checked = settings.desktopMode,
                    onCheckedChange = onToggleDesktopMode,
                    testTag = "dialog_desktop_mode_switch",
                )

                ShieldToggleRow(
                    icon = Icons.Rounded.PauseCircle,
                    title = "Pause Ad-Shield on this site",
                    subtitle = if (host != null) {
                        "Whitelist $host"
                    } else {
                        "Open a website to whitelist its domain"
                    },
                    checked = isSitePaused,
                    enabled = host != null,
                    onCheckedChange = {
                        if (host != null) {
                            onToggleSiteWhitelist(host)
                        }
                    },
                    testTag = "dialog_whitelist_switch",
                )

                HorizontalDivider(color = CatppuccinSurface0)

                // Pick on Page & Find in Page Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onPickElement,
                        enabled = !activeTab.isInternal,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinRed,
                            disabledContainerColor = CatppuccinSurface0.copy(alpha = 0.5f),
                            disabledContentColor = CatppuccinOverlay0,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_pick_element_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterCenterFocus,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pick on Page",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenFindInPage,
                        enabled = !activeTab.isInternal,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinBlue,
                            disabledContainerColor = CatppuccinSurface0.copy(alpha = 0.5f),
                            disabledContentColor = CatppuccinOverlay0,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_find_in_page_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FindInPage,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Find",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                // Bookmark Action Button
                FilledTonalButton(
                    onClick = onToggleBookmark,
                    enabled = !activeTab.isInternal,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isBookmarked) CatppuccinBlue else CatppuccinSurface0,
                        contentColor = if (isBookmarked) CatppuccinCrust else CatppuccinText,
                        disabledContainerColor = CatppuccinSurface0.copy(alpha = 0.5f),
                        disabledContentColor = CatppuccinOverlay0,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_bookmark_button"),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            activeTab.isInternal -> "Bookmark (Web Pages Only)"
                            isBookmarked -> "Bookmarked"
                            else -> "Bookmark This Page"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CatppuccinBase,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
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
private fun ShieldToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) CatppuccinBlue else CatppuccinOverlay0,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) CatppuccinText else CatppuccinOverlay0,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CatppuccinSubtext0,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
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
