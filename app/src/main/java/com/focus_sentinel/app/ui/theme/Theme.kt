package com.focus_sentinel.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

private val DarkAmmoled = Color(0xFF000000)
private val DarkSurface = Color(0xFF0A0A0A)
private val DarkSurfaceVariant = Color(0xFF121212)
private val DarkPrimary = Color(0xFF8AB4F8)
private val DarkSecondary = Color(0xFFCC8CFF)
private val DarkTertiary = Color(0xFF90CAF4)
private val LightPrimary = Color(0xFF1A2E4A)
private val LightSecondary = Color(0xFF6A4C93)
private val LightSurface = Color(0xFFF5F5F7)

val FocusTypography = androidx.compose.material3.Typography(
    titleLarge = androidx.compose.material3.TextStyle(fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    titleMedium = androidx.compose.material3.TextStyle(fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
    bodyLarge = androidx.compose.material3.TextStyle(fontSize = 16.sp),
    bodyMedium = androidx.compose.material3.TextStyle(fontSize = 14.sp),
    labelLarge = androidx.compose.material3.TextStyle(fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
)

private fun darkColorScheme(): ColorScheme = darkColorScheme(
    background = DarkAmmoled,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    primary = DarkPrimary,
    onPrimary = Color.Black,
    secondary = DarkSecondary,
    onSecondary = Color.Black,
    tertiary = DarkTertiary,
    onTertiary = Color.Black,
    error = Color(0xFFCF6679)
)

private fun lightColorScheme(): ColorScheme = lightColorScheme(
    background = LightSurface,
    surface = Color.White,
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightSecondary,
    onSecondary = Color.White,
    tertiary = Color(0xFF2E7D32),
    onTertiary = Color.White,
    error = Color(0xFFB3261E)
)

@Composable
fun FocusSentinelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        if (isAmoledBlack()) darkColorScheme().copy(background = DarkAmmoled, surface = DarkSurface)
        else darkColorScheme()
    } else lightColorScheme()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FocusTypography,
        content = content
    )
}

private fun isAmoledBlack(): Boolean = true

