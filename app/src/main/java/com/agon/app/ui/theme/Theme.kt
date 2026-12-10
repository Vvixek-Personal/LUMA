package com.agon.app.ui.theme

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

private val LightColorScheme = lightColorScheme(
    primary = Bronze,
    onPrimary = Color.White,
    primaryContainer = BronzeSoft,
    onPrimaryContainer = Ink,
    secondary = InkMuted,
    onSecondary = Color.White,
    secondaryContainer = PaperDim,
    onSecondaryContainer = Ink,
    tertiary = Bronze,
    onTertiary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperDim,
    onSurfaceVariant = InkMuted,
    surfaceContainer = PaperDim,
    surfaceContainerHigh = Color(0xFFE8E4DE),
    surfaceContainerLowest = Color.White,
    outline = Line,
    outlineVariant = Color(0xFFE6E1DA),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = GoldDeep,
    primaryContainer = GoldDeep,
    onPrimaryContainer = Gold,
    secondary = SandMuted,
    onSecondary = Night,
    secondaryContainer = NightChip,
    onSecondaryContainer = Sand,
    tertiary = Gold,
    onTertiary = GoldDeep,
    background = Night,
    onBackground = Sand,
    surface = Night,
    onSurface = Sand,
    surfaceVariant = NightChip,
    onSurfaceVariant = SandMuted,
    surfaceContainer = NightRaised,
    surfaceContainerHigh = NightChip,
    surfaceContainerLowest = Color(0xFF0C0B0A),
    outline = NightLine,
    outlineVariant = Color(0xFF2E2C2A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
)

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
        typography = LumaTypography,
        content = content,
    )
}
