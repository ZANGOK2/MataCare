package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val ElegantDarkColorScheme = darkColorScheme(
    primary = Lavender,
    onPrimary = DarkViolet,
    primaryContainer = AccentIndicator,
    onPrimaryContainer = Lavender,
    
    secondary = Lavender,
    onSecondary = DarkViolet,
    secondaryContainer = AccentIndicator,
    onSecondaryContainer = Lavender,
    
    tertiary = Pink80,
    onTertiary = Pink40,
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    
    background = DeepCharcoal,
    onBackground = LightGrey,
    
    surface = BentoBackground,
    onSurface = LightGrey,
    surfaceVariant = MainPhaseCardBg,
    onSurfaceVariant = Color(0xFFCAC4D0),
    
    outline = GrayText,
    outlineVariant = LightGrayBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Elegant Dark theme for MataCare privacy
    dynamicColor: Boolean = false, // Disable dynamic colors to keep brand consistency
    content: @Composable () -> Unit,
) {
    val colorScheme = ElegantDarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
