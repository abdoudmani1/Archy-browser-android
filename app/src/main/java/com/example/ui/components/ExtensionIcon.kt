package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinMauve
import com.example.ui.theme.CatppuccinRed
import com.example.ui.theme.CatppuccinYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private object RemoteIconCache {
    val bitmaps = ConcurrentHashMap<String, ImageBitmap>()
}

@Composable
fun ExtensionDataUriIcon(
    iconDataUri: String,
    id: String,
    kind: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(iconDataUri) {
        decodeRasterDataUri(iconDataUri)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(CatppuccinCrust),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val lower = id.lowercase()
            val (icon, tint) = when {
                lower.contains("ublock") || lower.contains("adblock") || lower.contains("adguard") ->
                    Icons.Rounded.Shield to CatppuccinRed
                kind.contains("UserScript") -> Icons.Rounded.Code to CatppuccinYellow
                kind.contains("UserStyle") -> Icons.Rounded.Palette to CatppuccinMauve
                else -> Icons.Rounded.Extension to CatppuccinBlue
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.62f),
            )
        }
    }
}

@Composable
fun RemoteAddonIcon(
    iconUrl: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(iconUrl) {
        mutableStateOf(if (iconUrl.isNotBlank()) RemoteIconCache.bitmaps[iconUrl] else null)
    }

    LaunchedEffect(iconUrl) {
        if (bitmap == null && iconUrl.startsWith("http")) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(iconUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6_000
                        readTimeout = 8_000
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        } else {
                            null
                        }
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                RemoteIconCache.bitmaps[iconUrl] = loaded
                bitmap = loaded
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(CatppuccinCrust),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Extension,
                contentDescription = null,
                tint = CatppuccinBlue,
                modifier = Modifier.size(size * 0.58f),
            )
        }
    }
}

private fun decodeRasterDataUri(dataUri: String): ImageBitmap? {
    if (!dataUri.startsWith("data:image/")) return null
    // BitmapFactory handles PNG, JPEG, WEBP, GIF; SVG falls back to crisp vector icon
    if (dataUri.startsWith("data:image/svg")) return null
    val commaIdx = dataUri.indexOf(',')
    if (commaIdx <= 0) return null
    val header = dataUri.substring(0, commaIdx)
    if (!header.contains(";base64")) return null
    return runCatching {
        val b64 = dataUri.substring(commaIdx + 1)
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}
