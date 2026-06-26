package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ChessGold,
    secondary = ChessSand,
    tertiary = ChessElectricCyan,
    background = ChessSlateDark,
    surface = ChessSurfaceGrey,
    onPrimary = ChessSlateDark,
    onSecondary = ChessSlateDark,
    onTertiary = ChessSlateDark,
    onBackground = ChessLightSquare,
    onSurface = ChessLightSquare
)

private val LightColorScheme = lightColorScheme(
    primary = Gold40,
    secondary = GoldGrey40,
    tertiary = ChessElectricCyan,
    background = ChessLightSquare,
    surface = ChessSand,
    onPrimary = ChessSlateDark,
    onSecondary = ChessSlateDark,
    onBackground = ChessSlateDark,
    onSurface = ChessSlateDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme by default for the premium chess-vibe
    dynamicColor: Boolean = false, // Disable dynamic colors to preserve our tailored brand colors!
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
