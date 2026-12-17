package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BrowserSettings
import com.example.ui.theme.CatppuccinBase
import com.example.ui.theme.CatppuccinBlue
import com.example.ui.theme.CatppuccinCrust
import com.example.ui.theme.CatppuccinSubtext0
import com.example.ui.theme.CatppuccinSurface0
import com.example.ui.theme.CatppuccinText
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun StartPageScreen(
    settings: BrowserSettings,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) CatppuccinBlue else CatppuccinSurface0,
        animationSpec = tween(durationMillis = 200),
        label = "startSearchBorder",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CatppuccinCrust)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val isWide = maxWidth >= 520.dp
        val logoSize = if (isWide) 80.dp else 56.dp
        val logoCorner = if (isWide) 16.dp else 14.dp
        val logoGap = if (isWide) 20.dp else 14.dp
        val titleFontSize = if (isWide) 44.sp else 30.sp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.archy_launcher_fg_1797533564135),
                    contentDescription = "Archy Browser logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(logoSize)
                        .clip(RoundedCornerShape(logoCorner)),
                )
                Spacer(modifier = Modifier.width(logoGap))
                Text(
                    text = "Archy Browser",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = titleFontSize,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = CatppuccinBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(24.dp),
                color = CatppuccinBase,
                border = BorderStroke(2.dp, borderColor),
                shadowElevation = 4.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search on ${settings.searchEngine.displayName}",
                            style = TextStyle(
                                color = CatppuccinSubtext0,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 18.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CatppuccinText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 18.sp,
                        ),
                        cursorBrush = SolidColor(CatppuccinBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val trimmed = query.trim()
                                if (trimmed.isNotEmpty()) {
                                    focusManager.clearFocus()
                                    onNavigate(trimmed)
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("start_search_input"),
                    )
                }
            }
        }
    }
}
