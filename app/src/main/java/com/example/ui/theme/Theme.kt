package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val QuickMeaningColorScheme =
  darkColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3256),
    onPrimaryContainer = BlueItalicHighlight,
    secondary = BlueItalicHighlight,
    onSecondary = Color(0xFF102442),
    background = DarkBg,
    onBackground = TextPrimaryWhite,
    surface = DarkSurface,
    onSurface = TextPrimaryWhite,
    surfaceVariant = DarkButtonSurface,
    onSurfaceVariant = TextSecondaryGray,
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    outline = DarkBorder,
    outlineVariant = DarkResultBorder,
  )

val QuickShapes =
  Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
  )

@Composable
fun LexiQuickTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = QuickMeaningColorScheme,
    typography = LexiTypography,
    shapes = QuickShapes,
    content = content,
  )
}
