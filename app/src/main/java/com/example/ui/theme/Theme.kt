package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = CivicNavy,
    onPrimary = Color.White,
    primaryContainer = CivicNavyContainer,
    onPrimaryContainer = OnCivicNavyContainer,
    secondary = MediterraneanAzure,
    onSecondary = Color.White,
    secondaryContainer = AzureContainer,
    onSecondaryContainer = OnAzureContainer,
    tertiary = SicilianGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = LimestoneBg,
    onBackground = InkPrimary,
    surface = PorcelainSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SlateOutline,
    error = StatusEmergencyRed,
    onError = Color.White,
    errorContainer = StatusEmergencyBg,
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF153860),
    onPrimaryContainer = Color(0xFFD6E4F7),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF04293B),
    secondaryContainer = Color(0xFF0D445E),
    onSecondaryContainer = Color(0xFFCDECFB),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = Color(0xFF5A3905),
    onTertiaryContainer = Color(0xFFFDECC8),
    background = DarkNavyBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF4A607A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun XilonCivitasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
