package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BrowserSettings
import com.example.model.InstalledExtension
import com.example.ui.components.ExtensionDataUriIcon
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
import com.example.ui.theme.CatppuccinSurface1
import com.example.ui.theme.CatppuccinText
import com.example.ui.theme.CatppuccinYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtensionsScreen(
    settings: BrowserSettings,
    installedExtensions: List<InstalledExtension>,
    onOpenStore: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleAdShield: (Boolean) -> Unit,
    onToggleUniversalDarkMode: (Boolean) -> Unit,
    onToggleExtensionEnabled: (String) -> Unit,
    onOpenExtensionOptions: (String) -> Unit,
    onRemoveExtension: (String) -> Unit,
    onImportLocalFile: (Uri, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val displayName = resolveDisplayName(context, uri)
            onImportLocalFile(uri, displayName)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatppuccinCrust),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "Extensions Manager",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CatppuccinText,
                    )
                    Text(
                        text = "archy://extensions",
                        style = MaterialTheme.typography.labelMedium,
                        color = CatppuccinSubtext0,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenStore,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CatppuccinBlue,
                            contentColor = CatppuccinCrust,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("extensions_open_store_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Open Add-on Store", fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinText,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("extensions_import_file_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Import .xpi / .js / .css", fontWeight = FontWeight.SemiBold)
                    }

                    FilledTonalButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinText,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("extensions_open_settings_button"),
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

            // Built-in Browser Extensions Card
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
                        text = "Built-In Browser Extensions",
                        style = MaterialTheme.typography.titleMedium,
                        color = CatppuccinYellow,
                    )

                    BuiltinExtensionRow(
                        icon = Icons.Rounded.Shield,
                        title = "Archy Ad-Shield",
                        subtitle = "Blocks banner ads, tracking domains, and skips YouTube ads.",
                        checked = settings.adShieldEnabled,
                        onCheckedChange = onToggleAdShield,
                        testTag = "ext_builtin_adshield_switch",
                    )

                    HorizontalDivider(color = CatppuccinSurface0)

                    BuiltinExtensionRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Universal Dark Mode",
                        subtitle = "Applies Catppuccin dark theme to bright websites.",
                        checked = settings.universalDarkMode,
                        onCheckedChange = onToggleUniversalDarkMode,
                        testTag = "ext_builtin_darkmode_switch",
                    )
                }
            }

            // Installed Firefox Add-ons (.xpi), UserScripts (.js), & Styles (.css)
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
                        text = "Installed Firefox Add-ons (.xpi), UserScripts (.js) & Styles (.css)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CatppuccinYellow,
                    )
                    Text(
                        text = "Tap the puzzle icon in the top bar, then tap an extension to open its popup UI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CatppuccinSubtext0,
                    )

                    if (installedExtensions.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CatppuccinMantle,
                            border = BorderStroke(1.dp, CatppuccinSurface0),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = CatppuccinBlue,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "No custom extensions installed yet. Install Firefox extensions from the Add-on Store or import a local .xpi, .js, or .css file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatppuccinSubtext0,
                                )
                            }
                        }
                    } else {
                        installedExtensions.forEach { ext ->
                            InstalledExtensionCard(
                                ext = ext,
                                onToggleEnabled = { onToggleExtensionEnabled(ext.id) },
                                onOpenOptions = if (ext.optionsRelPath != null) {
                                    { onOpenExtensionOptions(ext.id) }
                                } else {
                                    null
                                },
                                onRemove = { onRemoveExtension(ext.id) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BuiltinExtensionRow(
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
            modifier = Modifier.size(22.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledExtensionCard(
    ext: InstalledExtension,
    onToggleEnabled: () -> Unit,
    onOpenOptions: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CatppuccinMantle,
        border = BorderStroke(1.dp, CatppuccinSurface0),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("installed_ext_card_${ext.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExtensionDataUriIcon(
                    iconDataUri = ext.iconDataUri,
                    id = ext.id,
                    kind = ext.kind,
                    size = 40.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ext.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = CatppuccinText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CatppuccinSurface0,
                        ) {
                            Text(
                                text = "v${ext.version}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatppuccinSubtext0,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = ext.kind,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ext.enabled) CatppuccinGreen else CatppuccinRed,
                    )
                }
            }

            if (ext.description.isNotBlank()) {
                Text(
                    text = ext.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = CatppuccinSubtext1,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onOpenOptions != null) {
                    FilledTonalButton(
                        onClick = onOpenOptions,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatppuccinSurface0,
                            contentColor = CatppuccinBlue,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Options", fontWeight = FontWeight.SemiBold)
                    }
                }

                FilledTonalButton(
                    onClick = onToggleEnabled,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (ext.enabled) CatppuccinSurface0 else CatppuccinGreen,
                        contentColor = if (ext.enabled) CatppuccinText else CatppuccinCrust,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_ext_${ext.id}"),
                ) {
                    Text(
                        text = if (ext.enabled) "Disable" else "Enable",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                FilledTonalButton(
                    onClick = onRemove,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CatppuccinRed.copy(alpha = 0.18f),
                        contentColor = CatppuccinRed,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("remove_ext_${ext.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull()
}
