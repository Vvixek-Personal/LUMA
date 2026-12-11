package com.agon.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.agon.app.ui.motion.MotionTokens
import kotlinx.coroutines.delay

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPresetName: String = "default_blue",
    useAmoledBlack: Boolean = true,
    animateTransitions: Boolean = true,
    standardMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    MotionTokens.isStandardMotion = standardMotion
    val context = LocalContext.current

    val targetScheme = remember(darkTheme, colorPresetName, useAmoledBlack, context) {
        val base = when {
            colorPresetName == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            else -> {
                val palette = ThemePalettes.getById(colorPresetName)
                if (darkTheme) palette.darkScheme else palette.lightScheme
            }
        }
        if (darkTheme && useAmoledBlack) {
            base.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color.Black,
            )
        } else {
            base.copy(background = base.surface)
        }
    }

    var animating by remember { mutableStateOf(false) }
    LaunchedEffect(darkTheme, colorPresetName, useAmoledBlack) {
        if (animateTransitions) {
            animating = true
            delay(180)
            animating = false
        }
    }

    val colorScheme = if (animateTransitions && animating) {
        animateColorScheme(targetScheme)
    } else {
        targetScheme
    }

    val extendedColors = when {
        !darkTheme -> LightLumaExtendedColors
        useAmoledBlack -> AmoledLumaExtendedColors
        else -> DarkLumaExtendedColors
    }

    CompositionLocalProvider(LocalLumaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = lumaTypography(darkTheme = darkTheme),
            shapes = LumaShapes,
            content = content,
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 150, easing = FastOutSlowInEasing)
    val background by animateColorAsState(target.background, spec, label = "bg")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val surfaceDim by animateColorAsState(target.surfaceDim, spec, label = "surfaceDim")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "scl")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "scl0")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "sch")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "schh")
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    return target.copy(
        background = background,
        surface = surface,
        surfaceDim = surfaceDim,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
    )
}

@Composable
fun LumaStudioTheme(
    content: @Composable () -> Unit,
) {
    val currentPrimary = MaterialTheme.colorScheme.primary
    val studioScheme = darkColorScheme(
        primary = currentPrimary,
        onPrimary = Color(0xFF062E6F),
        primaryContainer = Color(0xFF3B2D4A),
        onPrimaryContainer = Color(0xFFF2DAFF),
        secondaryContainer = Color(0xFF1F3352),
        onSecondaryContainer = Color(0xFFD3E3FD),
        background = Color(0xFF0B0C0E),
        onBackground = Color(0xFFEEF1F7),
        surface = Color(0xFF0B0C0E),
        onSurface = Color(0xFFEEF1F7),
        surfaceVariant = Color(0xFF1E2128),
        onSurfaceVariant = Color(0xFF9AA0AE),
        surfaceDim = Color(0xFF0B0C0E),
        surfaceBright = Color(0xFF2D313B),
        surfaceContainerLowest = Color(0xFF0B0C0E),
        surfaceContainerLow = Color(0xFF14161B),
        surfaceContainer = Color(0xFF191C22),
        surfaceContainerHigh = Color(0xFF1E2128),
        surfaceContainerHighest = Color(0xFF272B34),
        outline = Color(0xFF838996),
        outlineVariant = Color(0xFF343844),
    )
    CompositionLocalProvider(LocalLumaColors provides DarkLumaExtendedColors) {
        MaterialTheme(
            colorScheme = studioScheme,
            typography = lumaTypography(darkTheme = true),
            shapes = LumaShapes,
            content = content,
        )
    }
}
