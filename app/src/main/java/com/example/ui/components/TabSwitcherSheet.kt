package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.MemoryProfile
import com.example.model.RamTelemetry
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinPeach
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinSurface1
import com.example.ui.theme.CatppuccinText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabSwitcherSheet(
    tabs: List<BrowserTab>,
    activeTabId: String,
    settings: BrowserSettings,
    telemetry: RamTelemetry,
    canOpenNewTab: Boolean,
    closedTabsCount: Int,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onOpenNewTab: () -> Unit,
    onReopenClosedTab: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CatppuccinBase,
        contentColor = CatppuccinText,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CatppuccinSurface1),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + Live RAM Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Open Tabs (${tabs.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CatppuccinText,
                    )
                    Text(
                        text = settings.memoryProfile.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = CatppuccinBlue,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatppuccinCrust,
                    border = BorderStroke(1.dp, CatppuccinSurface0),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = if (canOpenNewTab) CatppuccinGreen else CatppuccinRed,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${telemetry.appPssMb}/${telemetry.effectiveCapMb} MB · ${telemetry.perTabBudgetMb} MB/tab",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canOpenNewTab) CatppuccinText else CatppuccinRed,
                        )
                    }
                }
            }

            if (settings.memoryProfile == MemoryProfile.EXTREME_4GB && !canOpenNewTab) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatppuccinRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CatppuccinRed.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CatppuccinRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "4GB Extreme limit reached (${settings.extremeRamCapMb} MB cap, ${settings.bareMinTabMb} MB/tab minimum).",
                            style = MaterialTheme.typography.bodySmall,
                            color = CatppuccinRed,
                        )
                    }
                }
            }

            // Tab List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab.id) }
                            .testTag("tab_item_${tab.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) CatppuccinMantle else CatppuccinCrust,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) CatppuccinBlue else CatppuccinSurface0,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = if (isActive) CatppuccinBlue else CatppuccinSubtext0,
                                modifier = Modifier.size(20.dp),
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title.ifBlank { tab.url },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CatppuccinText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tab.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CatppuccinSubtext0,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (tab.isSuspended) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CatppuccinPeach.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "Suspended",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CatppuccinPeach,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            } else if (tab.adsBlockedOnPage > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CatppuccinRed.copy(alpha = 0.16f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = CatppuccinRed,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = tab.adsBlockedOnPage.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CatppuccinRed,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onCloseTab(tab.id) },
                                modifier = Modifier.testTag("close_tab_${tab.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close_tab),
                                    tint = CatppuccinSubtext0,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (closedTabsCount > 0) {
                    FilledTonalButton(
                        onClick = onReopenClosedTab,
                        enabled = canOpenNewTab,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinText,
                            disabledContainerColor = CatppuccinSurface0.copy(alpha = 0.5f),
                            disabledContentColor = CatppuccinSubtext0,
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("reopen_closed_tab_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Reopen",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // + New Tab / Remove tab for less RAM button
                Button(
                    onClick = onOpenNewTab,
                    enabled = canOpenNewTab,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CatppuccinBlue,
                        contentColor = CatppuccinCrust,
                        disabledContainerColor = CatppuccinSurface0,
                        disabledContentColor = CatppuccinRed,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("new_tab_button"),
                ) {
                    if (canOpenNewTab) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.new_tab),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.remove_tab_for_ram),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
