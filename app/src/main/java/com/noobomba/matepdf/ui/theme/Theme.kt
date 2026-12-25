package com.noobomba.matepdf.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = BrandBrown,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = BrandPeachLight,
    onPrimaryContainer = BrandInk,
    secondary = BrandPeach,
    background = BrandSurface,
    surface = BrandSurface,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF1E5DE)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandBrownDark,
    onPrimary = BrandInk,
    primaryContainer = BrandPeachDark,
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFFFE9DF),
    secondary = BrandBrownDark,
    background = BrandSurfaceDark,
    surface = BrandSurfaceDark
)

@Composable
fun MatePDFTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
