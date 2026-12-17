package com.ternakku.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GreenScheme = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF1B5E20),
    secondary = Color(0xFF8D6E63),
    secondaryContainer = Color(0xFFEFEBE9),
    background = Color(0xFFF7FAF5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8F0E5),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF7A1010)
)

@Composable
fun TernakTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GreenScheme, content = content)
}
