package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InstalledExtension
import com.example.model.StoreAddonItem
import com.example.ui.components.RemoteAddonIcon
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSubtext1
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinText
import com.example.ui.theme.CatppuccinYellow
import com.example.ui.theme.PlusJakartaSansFamily
import java.text.NumberFormat

private val StoreCategories = listOf(
    "Featured" to "",
    "YouTube" to "youtube",
    "Privacy" to "privacy",
    "Dark Themes" to "dark mode",
    "Productivity" to "productivity",
    "Translate" to "translate",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreScreen(
    query: String,
    items: List<StoreAddonItem>,
    installedExtensions: List<InstalledExtension>,
    installingAddons: Set<String>,
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onInstallAddon: (String, String) -> Unit,
    onOpenExtensionsManager: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    val installedSlugs = remember(installedExtensions) {
        installedExtensions.map { it.id }.toSet()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatppuccinCrust),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            text = "Archy Add-on Store",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CatppuccinBlue,
                        )
                        Text(
                            text = "Firefox WebExtensions (.xpi) via addons.mozilla.org",
                            style = MaterialTheme.typography.labelMedium,
                            color = CatppuccinSubtext0,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenExtensionsManager,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinSurface0,
                                contentColor = CatppuccinText,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("store_manage_installed_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Manage Installed (${installedExtensions.size})",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CatppuccinSurface0,
                                contentColor = CatppuccinText,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Settings", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CatppuccinGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CatppuccinGreen),
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatppuccinGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CatppuccinRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CatppuccinRed),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = CatppuccinRed,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = { onSearch(query.ifBlank { null }) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CatppuccinSurface0,
                                    contentColor = CatppuccinText,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val borderCol = if (searchFocused) CatppuccinBlue else CatppuccinSurface0
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CatppuccinBase)
                            .border(1.5.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CatppuccinOverlay0,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search Firefox Add-ons (uBlock, Dark Reader…)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CatppuccinSubtext0,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onSearch(query.ifBlank { null })
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused }
                                    .testTag("store_search_input"),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSearch(query.ifBlank { null })
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CatppuccinBlue,
                            contentColor = CatppuccinCrust,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("store_search_button"),
                    ) {
                        Text("Search", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoreCategories.forEach { (label, catQuery) ->
                        val active = (catQuery.isEmpty() && query.isBlank()) ||
                            (catQuery.isNotEmpty() && query.equals(catQuery, ignoreCase = true))
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSearch(catQuery) }
                                .testTag("store_cat_${label.lowercase().replace(' ', '_')}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) CatppuccinBlue else CatppuccinBase,
                            border = BorderStroke(
                                1.dp,
                                if (active) CatppuccinBlue else CatppuccinSurface0,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) CatppuccinCrust else CatppuccinSubtext0,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = CatppuccinBlue)
                            Text(
                                text = "Fetching from Firefox Add-ons Store…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CatppuccinSubtext0,
                            )
                        }
                    }
                }
            } else if (items.isEmpty() && errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CatppuccinBase,
                        border = BorderStroke(1.dp, CatppuccinSurface0),
                    ) {
                        Text(
                            text = "No matching Firefox extensions found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatppuccinSubtext0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            } else {
                items(items, key = { it.slug }) { item ->
                    val isInstalled = installedSlugs.contains(item.slug)
                    val isInstalling = installingAddons.contains(item.slug)
                    StoreAddonCard(
                        item = item,
                        isInstalled = isInstalled,
                        isInstalling = isInstalling,
                        onInstall = { onInstallAddon(item.slug, item.xpiUrl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreAddonCard(
    item: StoreAddonItem,
    isInstalled: Boolean,
    isInstalling: Boolean,
    onInstall: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CatppuccinBase,
        border = BorderStroke(1.dp, CatppuccinSurface0),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_addon_${item.slug}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RemoteAddonIcon(iconUrl = item.iconUrl, size = 46.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CatppuccinText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "by ${item.author}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CatppuccinSubtext0,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = CatppuccinSubtext1,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            HorizontalDivider(color = CatppuccinSurface0)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val usersText = if (item.averageDailyUsers > 0L) {
                    "${NumberFormat.getInstance().format(item.averageDailyUsers)} users"
                } else {
                    "Firefox Add-on"
                }
                Text(
                    text = usersText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CatppuccinOverlay0,
                )

                when {
                    isInstalled -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CatppuccinGreen,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = CatppuccinCrust,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Installed",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CatppuccinCrust,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    isInstalling -> {
                        FilledTonalButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                disabledContainerColor = CatppuccinYellow,
                                disabledContentColor = CatppuccinCrust,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CatppuccinCrust,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Installing…", fontWeight = FontWeight.Bold)
                        }
                    }

                    else -> {
                        Button(
                            onClick = onInstall,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CatppuccinBlue,
                                contentColor = CatppuccinCrust,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("store_install_${item.slug}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Install to Archy", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
