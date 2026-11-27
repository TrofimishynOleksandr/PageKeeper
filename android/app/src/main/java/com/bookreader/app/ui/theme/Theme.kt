package com.bookreader.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bookreader.app.data.prefs.AppTheme
import com.bookreader.app.data.prefs.ReaderTheme

// Palette from section 3.1 of the coursework (table 3)
private val LightColors = lightColorScheme(
    primary = Color(0xFF6D4C41),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8D6CC),
    onPrimaryContainer = Color(0xFF2C1A12),
    secondaryContainer = Color(0xFFE8D6CC),
    onSecondaryContainer = Color(0xFF2C1A12),
    background = Color(0xFFFFFBF8),
    onBackground = Color(0xFF1F1B18),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF1F1B18),
    surfaceVariant = Color(0xFFF3EAE4),
    onSurfaceVariant = Color(0xFF6F625B),
    surfaceContainer = Color(0xFFF3EAE4),
    outline = Color(0xFFCBBFB8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD7B8A8),
    onPrimary = Color(0xFF3E2723),
    primaryContainer = Color(0xFF55392F),
    onPrimaryContainer = Color(0xFFF5DDD1),
    secondaryContainer = Color(0xFF55392F),
    onSecondaryContainer = Color(0xFFF5DDD1),
    background = Color(0xFF1C1B1A),
    onBackground = Color(0xFFECE0DA),
    surface = Color(0xFF1C1B1A),
    onSurface = Color(0xFFECE0DA),
    surfaceVariant = Color(0xFF2B2725),
    onSurfaceVariant = Color(0xFFBFB2AA),
    surfaceContainer = Color(0xFF2B2725),
    outline = Color(0xFF4F4540),
)

@Composable
fun BookReaderTheme(appTheme: AppTheme, content: @Composable () -> Unit) {
    val dark = when (appTheme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}

/** Background and text colors of the reading themes (table 4); panel is for the reader's top and bottom panels. */
data class ReaderColors(val background: Color, val text: Color, val panel: Color, val isDark: Boolean = false)

fun ReaderTheme.colors(): ReaderColors = when (this) {
    ReaderTheme.LIGHT -> ReaderColors(Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xFFF1F1F1))
    ReaderTheme.SEPIA -> ReaderColors(Color(0xFFF4ECD8), Color(0xFF5B4636), Color(0xFFE9DEC3))
    ReaderTheme.DARK -> ReaderColors(Color(0xFF121212), Color(0xFFDADADA), Color(0xFF242424), isDark = true)
}
