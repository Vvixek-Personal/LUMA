package com.agon.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LumaExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val star: Color,
    val onMediaScrim: Color,
    val glassFill: Color,
    val glassHighlight: Color,
    val glassBorder: Color,
)

val LightLumaExtendedColors = LumaExtendedColors(
    success = Color(0xFF10B981),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD1FAE5),
    star = Color(0xFFE0A400),
    onMediaScrim = Color(0xFFFFFFFF),
    glassFill = Color(0xB8FFFFFF),
    glassHighlight = Color(0x66FFFFFF),
    glassBorder = Color(0x88FFFFFF),
)

val DarkLumaExtendedColors = LumaExtendedColors(
    success = Color(0xFF34D399),
    onSuccess = Color(0xFF00382A),
    successContainer = Color(0xFF0B3D2E),
    star = Color(0xFFFFD700),
    onMediaScrim = Color(0xFFFFFFFF),
    glassFill = Color(0xB8181A20),
    glassHighlight = Color(0x33FFFFFF),
    glassBorder = Color(0x3DFFFFFF),
)

val AmoledLumaExtendedColors = LumaExtendedColors(
    success = Color(0xFF3DDC97),
    onSuccess = Color(0xFF00291E),
    successContainer = Color(0xFF08251B),
    star = Color(0xFFFFD54A),
    onMediaScrim = Color(0xFFFFFFFF),
    glassFill = Color(0xC2121318),
    glassHighlight = Color(0x33FFFFFF),
    glassBorder = Color(0x38FFFFFF),
)

val LocalLumaColors = staticCompositionLocalOf { LightLumaExtendedColors }

val MaterialTheme.lumaColors: LumaExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalLumaColors.current
