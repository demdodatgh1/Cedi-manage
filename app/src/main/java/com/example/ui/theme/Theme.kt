package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = TechCyan,
    secondary = TechCyan,
    tertiary = TechCyan,
    background = DarkSlateBg,
    surface = TerminalCardBg,
    onBackground = PureWhite,
    onSurface = PureWhite,
    onPrimary = DarkSlateBg,
    error = AlertRed
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
