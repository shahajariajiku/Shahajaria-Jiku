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

private val DarkColorScheme = darkColorScheme(
    primary = ElectricOrange,
    secondary = CyberTeal,
    tertiary = BengalGoldAccent,
    background = DeepSlateGrey,
    surface = SolidCarbon,
    onPrimary = Color.White,
    onSecondary = PureInkBlack,
    onTertiary = PureInkBlack,
    onBackground = BrightCreamText,
    onSurface = BrightCreamText,
    surfaceVariant = MediumSteel,
    outline = SoftGreyBorder
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricOrange,
    secondary = CyberTeal,
    tertiary = BengalGoldAccent,
    background = Color(0xFFF6F6FA),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = Color(0xFF111115),
    onSurface = Color(0xFF111115),
    surfaceVariant = Color(0xFFEDEDFA),
    outline = Color(0xFFD0D0E2)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Dark Theme by default for the premium editorial cinematic feeling
    dynamicColor: Boolean = false, // Disable dynamic colors by default to preserve the premium branded styling
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
