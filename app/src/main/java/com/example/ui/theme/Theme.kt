package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CatppuccinMochaColorScheme = darkColorScheme(
    primary = CatppuccinBlue,
    onPrimary = CatppuccinCrust,
    primaryContainer = CatppuccinSurface0,
    onPrimaryContainer = CatppuccinBlue,
    secondary = CatppuccinGreen,
    onSecondary = CatppuccinCrust,
    secondaryContainer = CatppuccinSurface0,
    onSecondaryContainer = CatppuccinGreen,
    tertiary = CatppuccinMauve,
    onTertiary = CatppuccinCrust,
    tertiaryContainer = CatppuccinSurface0,
    onTertiaryContainer = CatppuccinMauve,
    background = CatppuccinCrust,
    onBackground = CatppuccinText,
    surface = CatppuccinBase,
    onSurface = CatppuccinText,
    surfaceVariant = CatppuccinSurface0,
    onSurfaceVariant = CatppuccinSubtext0,
    surfaceContainerLowest = CatppuccinCrust,
    surfaceContainerLow = CatppuccinMantle,
    surfaceContainer = CatppuccinBase,
    surfaceContainerHigh = CatppuccinSurface0,
    surfaceContainerHighest = CatppuccinSurface1,
    outline = CatppuccinSurface0,
    outlineVariant = CatppuccinSurface1,
    error = CatppuccinRed,
    onError = CatppuccinCrust,
    errorContainer = CatppuccinSurface0,
    onErrorContainer = CatppuccinRed,
)

private val ArchyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ArchyBrowserTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = CatppuccinMochaColorScheme,
        typography = ArchyTypography,
        shapes = ArchyShapes,
        content = content,
    )
}
