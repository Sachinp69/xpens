package com.xpens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF4F46E5), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF), onPrimaryContainer = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFFE0E7FF), onSecondaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF6F7FB), onBackground = Color(0xFF111827),
    surface = Color.White, onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF0F6), onSurfaceVariant = Color(0xFF6B7280),
    outline = Color(0xFFD1D5DB), outlineVariant = Color(0xFFE5E7EB),
    error = Color(0xFFDC2626)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF818CF8), onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81), onPrimaryContainer = Color(0xFFE0E7FF),
    secondaryContainer = Color(0xFF312E81), onSecondaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF0F1115), onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF181B22), onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF232733), onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF374151), outlineVariant = Color(0xFF2A2F3A),
    error = Color(0xFFF87171)
)

@Composable
fun XTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

private val palette = listOf(
    Color(0xFF6A1B9A), Color(0xFFC62828), Color(0xFF827717), Color(0xFF4527A0),
    Color(0xFF00695C), Color(0xFFEF6C00), Color(0xFF1565C0), Color(0xFF37474F)
)

fun catColor(c: String): Color = when (c) {
    "Food" -> Color(0xFFEF6C00)
    "Groceries" -> Color(0xFF2E7D32)
    "Transport" -> Color(0xFF1565C0)
    "Utility" -> Color(0xFF00838F)
    "Shopping" -> Color(0xFFAD1457)
    "Other" -> Color(0xFF6D4C41)
    Categorizer.NONE -> Color(0xFF9E9E9E)
    else -> palette[(c.lowercase().hashCode() and 0x7fffffff) % palette.size]
}
