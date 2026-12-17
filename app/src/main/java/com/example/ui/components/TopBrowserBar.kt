package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArchyInternalUrls
import com.example.model.BrowserTab
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinGreen
import com.example.ui.theme.CatppuccinMantle
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinPeach
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinText
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun TopBrowserBar(
    activeTab: BrowserTab,
    tabCount: Int,
    extensionCount: Int,
    adShieldEnabled: Boolean,
    isSitePaused: Boolean,
    canNavigateBack: Boolean,
    onBackClick: () -> Unit,
    onReloadStopClick: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onAdShieldClick: () -> Unit,
    onExtensionsClick: () -> Unit,
    onTabSwitcherClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var addressText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(
            if (activeTab.url == ArchyInternalUrls.START) "" else activeTab.url,
        )
    }

    LaunchedEffect(activeTab.url, isFocused) {
        if (!isFocused) {
            addressText = if (activeTab.url == ArchyInternalUrls.START) "" else activeTab.url
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (activeTab.progress.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 160),
        label = "loadProgress",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CatppuccinMantle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                IconButton(
                    onClick = onBackClick,
                    enabled = canNavigateBack,
                    modifier = Modifier.testTag("back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = if (canNavigateBack) CatppuccinText else CatppuccinOverlay0,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Address / Search Field
                val borderColor = if (isFocused) CatppuccinBlue else CatppuccinSurface0
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CatppuccinBase)
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                        .padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (activeTab.url.startsWith("https://")) {
                            Icons.Rounded.Lock
                        } else {
                            Icons.Rounded.Public
                        },
                        contentDescription = null,
                        tint = when {
                            activeTab.url.startsWith("https://") -> CatppuccinGreen
                            activeTab.isInternal -> CatppuccinBlue
                            else -> CatppuccinSubtext0
                        },
                        modifier = Modifier.size(15.dp),
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (addressText.isEmpty() && !isFocused) {
                            Text(
                                text = if (activeTab.url == ArchyInternalUrls.START) {
                                    stringResource(R.string.address_placeholder)
                                } else {
                                    activeTab.url
                                },
                                style = TextStyle(
                                    color = CatppuccinSubtext0,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.5.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        BasicTextField(
                            value = addressText,
                            onValueChange = { addressText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = CatppuccinText,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.5.sp,
                            ),
                            cursorBrush = SolidColor(CatppuccinBlue),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Go,
                                keyboardType = KeyboardType.Uri,
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    val query = addressText.trim()
                                    if (query.isNotEmpty()) {
                                        onSubmitAddress(query)
                                    }
                                    focusManager.clearFocus()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    isFocused = focusState.isFocused
                                    if (focusState.isFocused && addressText.isEmpty() && activeTab.url != ArchyInternalUrls.START) {
                                        addressText = activeTab.url
                                    }
                                }
                                .testTag("address_bar_input"),
                        )
                    }

                    if (isFocused && addressText.isNotEmpty()) {
                        IconButton(
                            onClick = { addressText = "" },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_address),
                                tint = CatppuccinSubtext0,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else if (!activeTab.isInternal) {
                        IconButton(
                            onClick = onReloadStopClick,
                            modifier = Modifier.testTag("reload_button"),
                        ) {
                            Icon(
                                imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (activeTab.isLoading) {
                                    stringResource(R.string.cd_stop)
                                } else {
                                    stringResource(R.string.cd_reload)
                                },
                                tint = CatppuccinSubtext0,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                // Ad-Shield Button with Live Counter Badge
                val shieldTint = when {
                    !adShieldEnabled -> CatppuccinOverlay0
                    isSitePaused -> CatppuccinPeach
                    else -> CatppuccinGreen
                }
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onAdShieldClick,
                        modifier = Modifier.testTag("ad_shield_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = stringResource(R.string.cd_ad_shield),
                            tint = shieldTint,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    val badgeCount = activeTab.adsBlockedOnPage
                    val badgeBg = if (badgeCount > 0) CatppuccinRed else CatppuccinSurface0
                    val badgeFg = if (badgeCount > 0) CatppuccinCrust else CatppuccinSubtext0
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 5.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = badgeFg,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFamily,
                            lineHeight = 10.sp,
                        )
                    }
                }

                // Extensions Puzzle Button
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onExtensionsClick,
                        modifier = Modifier.testTag("extensions_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = stringResource(R.string.cd_extensions),
                            tint = if (activeTab.url == ArchyInternalUrls.EXTENSIONS ||
                                activeTab.url == ArchyInternalUrls.STORE
                            ) {
                                CatppuccinBlue
                            } else {
                                CatppuccinText
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (extensionCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 5.dp)
                                .clip(CircleShape)
                                .background(CatppuccinBlue)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (extensionCount > 9) "9+" else extensionCount.toString(),
                                color = CatppuccinCrust,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily,
                                lineHeight = 10.sp,
                            )
                        }
                    }
                }

                // Extensions Puzzle Button
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onExtensionsClick,
                        modifier = Modifier.testTag("extensions_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = stringResource(R.string.cd_extensions),
                            tint = if (activeTab.url == ArchyInternalUrls.EXTENSIONS ||
                                activeTab.url == ArchyInternalUrls.STORE
                            ) {
                                CatppuccinBlue
                            } else {
                                CatppuccinText
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (extensionCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 5.dp)
                                .clip(CircleShape)
                                .background(CatppuccinBlue)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (extensionCount > 9) "9+" else extensionCount.toString(),
                                color = CatppuccinCrust,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily,
                                lineHeight = 10.sp,
                            )
                        }
                    }
                }

                // Tab Switcher Button showing open tab count
                IconButton(
                    onClick = onTabSwitcherClick,
                    modifier = Modifier.testTag("tab_switcher_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.8.dp, CatppuccinText, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tabCount.toString(),
                            color = CatppuccinText,
                            fontSize = if (tabCount > 9) 10.sp else 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFamily,
                        )
                    }
                }

                // Settings Button -> archy://settings
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = if (activeTab.url == ArchyInternalUrls.SETTINGS) {
                            CatppuccinBlue
                        } else {
                            CatppuccinText
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = activeTab.isLoading,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(220)),
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = CatppuccinBlue,
                    trackColor = CatppuccinBase,
                )
            }

            if (!activeTab.isLoading) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = CatppuccinSurface0,
                )
            }
        }
    }
}
