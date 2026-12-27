package com.overwiper.android.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val RefinedDarkColorScheme = darkColorScheme(
    primary = BrandBlueLight,
    onPrimary = SlateBackground,
    primaryContainer = SlateSurfaceElevated,
    onPrimaryContainer = BrandBlueLight,
    secondary = StatusSuccess,
    onSecondary = SlateBackground,
    secondaryContainer = SlateSurfaceElevated,
    onSecondaryContainer = StatusSuccess,
    tertiary = BrandBlue,
    onTertiary = TextPrimary,
    background = SlateBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    outlineVariant = SlateBorderSubtle,
    error = StatusAlert,
    onError = SlateBackground
)

@Composable
fun OverWiperTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = RefinedDarkColorScheme,
        typography = Typography,
        content = content
    )
}
