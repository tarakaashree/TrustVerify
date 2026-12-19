package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AuraElectricBlue,
    onPrimary = Color.White,
    primaryContainer = AuraBrightIndigo,
    onPrimaryContainer = Color.White,
    secondary = AuraMagentaPink,
    onSecondary = Color.White,
    secondaryContainer = AuraRoyalViolet,
    onSecondaryContainer = Color.White,
    tertiary = AuraCoralRose,
    onTertiary = Color.White,
    error = DangerRed,
    errorContainer = DangerContainer,
    background = DeepNavyBg,
    onBackground = TextLight,
    surface = CardNavySurface,
    onSurface = TextLight,
    surfaceVariant = ElevatedNavySurface,
    onSurfaceVariant = TextMuted,
    outline = BorderNavy
)

private val LightColorScheme = lightColorScheme(
    primary = AuraElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = AuraBrightIndigo,
    secondary = AuraVividPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = AuraMagentaPink,
    tertiary = AuraCoralRose,
    onTertiary = Color.White,
    error = DangerRed,
    errorContainer = Color(0xFFFFE4E6),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    outline = LightBorder
)

@Composable
fun TrustVerifyTheme(
    darkTheme: Boolean = true, // Default to stunning glowing dark aura
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    TrustVerifyTheme(darkTheme = darkTheme, content = content)
}
