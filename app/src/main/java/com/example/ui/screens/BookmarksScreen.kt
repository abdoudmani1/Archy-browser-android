package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.UrlUtils
import com.example.model.BookmarkEntry
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinMauve
import com.example.ui.theme.CatppuccinOverlay0
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinSky
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinText

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntry>,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatppuccinCrust),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(
                    text = "Bookmarks (${bookmarks.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CatppuccinText,
                )
                Text(
                    text = "archy://bookmarks",
                    style = MaterialTheme.typography.labelMedium,
                    color = CatppuccinSubtext0,
                )
            }

            if (bookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = CatppuccinOverlay0,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "No bookmarks saved",
                            style = MaterialTheme.typography.titleMedium,
                            color = CatppuccinText,
                        )
                        Text(
                            text = "Tap the Ad-Shield icon on any webpage to bookmark it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatppuccinSubtext0,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(bookmarks, key = { it.url }) { bookmark ->
                        val domain = UrlUtils.extractHost(bookmark.url) ?: "saved"
                        val monogram = domain.firstOrNull()?.uppercaseChar()?.toString() ?: "B"
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenUrl(bookmark.url) }
                                .testTag("bookmark_item_${bookmark.url}"),
                            shape = RoundedCornerShape(16.dp),
                            color = CatppuccinBase,
                            border = BorderStroke(1.dp, CatppuccinSurface0),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CatppuccinSurface0),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = monogram,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CatppuccinMauve,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = bookmark.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CatppuccinText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = CatppuccinSurface0,
                                        ) {
                                            Text(
                                                text = domain,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CatppuccinSky,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = bookmark.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CatppuccinSubtext0,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBookmark(bookmark.url) },
                                    modifier = Modifier.testTag("delete_bookmark_${bookmark.url}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = CatppuccinRed,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
