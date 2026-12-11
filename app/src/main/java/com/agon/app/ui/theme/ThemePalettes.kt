package com.agon.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs

data class ThemePalette(
    val id: String,
    val name: String,
    val seed: Color,
    val swatchTL: Color,
    val swatchTR: Color,
    val swatchBL: Color,
    val swatchBR: Color,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
)

object ThemePalettes {

    private fun tonalPalette(seed: Color, dark: Boolean): ColorScheme {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed.toArgbInt(), hsv)
        val h = hsv[0]
        val s = hsv[1].coerceIn(0.22f, 0.92f)

        val secondaryHue = (h + 24f) % 360f
        val tertiaryHue = (h + 58f) % 360f
        val neutralSat = (s * 0.14f).coerceIn(0.03f, 0.12f)
        val neutralVarSat = (s * 0.22f).coerceIn(0.06f, 0.18f)

        fun hsl(hue: Float, sat: Float, light: Float): Color {
            return Color.hsl(
                hue = ((hue % 360f) + 360f) % 360f,
                saturation = sat.coerceIn(0f, 1f),
                lightness = light.coerceIn(0f, 1f),
            )
        }

        return if (!dark) {
            val primary = hsl(h, s, 0.42f)
            val primaryContainer = hsl(h, (s * 0.85f), 0.90f)
            val onPrimaryContainer = hsl(h, s, 0.15f)
            val secondary = hsl(secondaryHue, (s * 0.55f), 0.44f)
            val secondaryContainer = hsl(secondaryHue, (s * 0.65f), 0.91f)
            val onSecondaryContainer = hsl(secondaryHue, (s * 0.7f), 0.16f)
            val tertiary = hsl(tertiaryHue, (s * 0.65f), 0.44f)
            val tertiaryContainer = hsl(tertiaryHue, (s * 0.72f), 0.89f)
            val onTertiaryContainer = hsl(tertiaryHue, (s * 0.75f), 0.15f)
            val surface = hsl(h, neutralSat, 0.975f)
            lightColorScheme(
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                background = surface,
                onBackground = hsl(h, neutralSat, 0.11f),
                surface = surface,
                onSurface = hsl(h, neutralSat, 0.11f),
                surfaceVariant = hsl(h, neutralVarSat, 0.90f),
                onSurfaceVariant = hsl(h, neutralVarSat, 0.34f),
                surfaceDim = hsl(h, neutralSat, 0.89f),
                surfaceBright = hsl(h, neutralSat, 0.99f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = hsl(h, neutralSat, 0.955f),
                surfaceContainer = hsl(h, neutralSat, 0.935f),
                surfaceContainerHigh = hsl(h, neutralSat, 0.91f),
                surfaceContainerHighest = hsl(h, neutralSat, 0.885f),
                outline = hsl(h, neutralVarSat, 0.52f),
                outlineVariant = hsl(h, neutralVarSat, 0.82f),
                error = Color(0xFFBA1A1A),
                onError = Color.White,
                errorContainer = Color(0xFFFFDAD6),
                onErrorContainer = Color(0xFF410002),
            )
        } else {
            val primary = hsl(h, (s * 0.88f), 0.76f)
            val onPrimary = hsl(h, s, 0.18f)
            val primaryContainer = hsl(h, (s * 0.76f), 0.27f)
            val onPrimaryContainer = hsl(h, (s * 0.88f), 0.91f)
            val secondary = hsl(secondaryHue, (s * 0.58f), 0.78f)
            val onSecondary = hsl(secondaryHue, (s * 0.65f), 0.18f)
            val secondaryContainer = hsl(secondaryHue, (s * 0.52f), 0.26f)
            val onSecondaryContainer = hsl(secondaryHue, (s * 0.65f), 0.90f)
            val tertiary = hsl(tertiaryHue, (s * 0.68f), 0.78f)
            val onTertiary = hsl(tertiaryHue, (s * 0.7f), 0.18f)
            val tertiaryContainer = hsl(tertiaryHue, (s * 0.58f), 0.27f)
            val onTertiaryContainer = hsl(tertiaryHue, (s * 0.7f), 0.90f)
            val surface = hsl(h, neutralSat, 0.085f)
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = onTertiary,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                background = surface,
                onBackground = hsl(h, neutralSat, 0.91f),
                surface = surface,
                onSurface = hsl(h, neutralSat, 0.91f),
                surfaceVariant = hsl(h, neutralVarSat, 0.21f),
                onSurfaceVariant = hsl(h, neutralVarSat, 0.74f),
                surfaceDim = hsl(h, neutralSat, 0.06f),
                surfaceBright = hsl(h, neutralSat, 0.23f),
                surfaceContainerLowest = hsl(h, neutralSat, 0.055f),
                surfaceContainerLow = hsl(h, neutralSat, 0.105f),
                surfaceContainer = hsl(h, neutralSat, 0.13f),
                surfaceContainerHigh = hsl(h, neutralSat, 0.165f),
                surfaceContainerHighest = hsl(h, neutralSat, 0.205f),
                outline = hsl(h, neutralVarSat, 0.56f),
                outlineVariant = hsl(h, neutralVarSat, 0.28f),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
            )
        }
    }

    private fun Color.toArgbInt(): Int {
        val a = (alpha * 255f).toInt() and 0xFF
        val r = (red * 255f).toInt() and 0xFF
        val g = (green * 255f).toInt() and 0xFF
        val b = (blue * 255f).toInt() and 0xFF
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun build(
        id: String,
        name: String,
        seed: Long,
        tl: Long,
        tr: Long,
        bl: Long,
        br: Long,
    ): ThemePalette {
        val seedColor = Color(seed)
        return ThemePalette(
            id = id,
            name = name,
            seed = seedColor,
            swatchTL = Color(tl),
            swatchTR = Color(tr),
            swatchBL = Color(bl),
            swatchBR = Color(br),
            lightScheme = tonalPalette(seedColor, dark = false),
            darkScheme = tonalPalette(seedColor, dark = true),
        )
    }

    private val lumaWarmthLight = lightColorScheme(
        primary = Bronze,
        onPrimary = Color.White,
        primaryContainer = BronzeSoft,
        onPrimaryContainer = Ink,
        secondary = InkMuted,
        onSecondary = Color.White,
        secondaryContainer = PaperDim,
        onSecondaryContainer = Ink,
        tertiary = Color(0xFF7B6B58),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEBE0D4),
        onTertiaryContainer = Ink,
        background = Paper,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = PaperDim,
        onSurfaceVariant = InkMuted,
        surfaceDim = Color(0xFFE5E0D9),
        surfaceBright = Color(0xFFFAF9F6),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF2EFEA),
        surfaceContainer = PaperDim,
        surfaceContainerHigh = Color(0xFFE8E4DE),
        surfaceContainerHighest = Color(0xFFE0DBD3),
        outline = Line,
        outlineVariant = Color(0xFFE6E1DA),
        error = Color(0xFFB3261E),
        onError = Color.White,
    )

    private val lumaWarmthDark = darkColorScheme(
        primary = Gold,
        onPrimary = GoldDeep,
        primaryContainer = GoldDeep,
        onPrimaryContainer = Gold,
        secondary = SandMuted,
        onSecondary = Night,
        secondaryContainer = NightChip,
        onSecondaryContainer = Sand,
        tertiary = Color(0xFFCBB091),
        onTertiary = GoldDeep,
        tertiaryContainer = Color(0xFF342C24),
        onTertiaryContainer = Sand,
        background = Night,
        onBackground = Sand,
        surface = Night,
        onSurface = Sand,
        surfaceVariant = NightChip,
        onSurfaceVariant = SandMuted,
        surfaceDim = Color(0xFF0E0D0C),
        surfaceBright = Color(0xFF2F2D2B),
        surfaceContainerLowest = Color(0xFF0C0B0A),
        surfaceContainerLow = Color(0xFF161514),
        surfaceContainer = NightRaised,
        surfaceContainerHigh = NightChip,
        surfaceContainerHighest = Color(0xFF33312E),
        outline = NightLine,
        outlineVariant = Color(0xFF2E2C2A),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
    )

    val all: List<ThemePalette> = listOf(
        build("default_blue", "Photon Blue", 0xFF0066FF, 0xFF82B1FF, 0xFFADC6FF, 0xFF2979FF, 0xFF003D99),
        build("sky_blue", "Sky Blue", 0xFF0288D1, 0xFF81D4FA, 0xFFB3E5FC, 0xFF00B0FF, 0xFF01579B),
        ThemePalette(
            id = "luma_warmth",
            name = "Luma Warmth",
            seed = Bronze,
            swatchTL = Gold,
            swatchTR = BronzeSoft,
            swatchBL = Bronze,
            swatchBR = GoldDeep,
            lightScheme = lumaWarmthLight,
            darkScheme = lumaWarmthDark,
        ),
        build("royal_amethyst", "Royal Amethyst", 0xFF7C4DFF, 0xFFB388FF, 0xFFEDE7F6, 0xFF7C4DFF, 0xFF311B92),
        build("emerald_mint", "Emerald Mint", 0xFF00C853, 0xFF69F0AE, 0xFFB9F6CA, 0xFF00E676, 0xFF00600F),
        build("aqua_turquoise", "Aqua Turquoise", 0xFF00B4D8, 0xFF84FFFF, 0xFFE0F7FA, 0xFF00E5FF, 0xFF006064),
        build("sunset_orange", "Sunset Orange", 0xFFFF6D00, 0xFFFFAB40, 0xFFFFE0B2, 0xFFFF6D00, 0xFFBF360C),
        build("rich_gold", "Rich Gold", 0xFFD4AF37, 0xFFFFE082, 0xFFFFF8E1, 0xFFFFD54F, 0xFF7F6000),
        build("crimson_ruby", "Crimson Ruby", 0xFFD32F2F, 0xFFFF5252, 0xFFFFCDD2, 0xFFFF1744, 0xFF7F0000),
        build("bubblegum_pink", "Bubblegum Pink", 0xFFF06292, 0xFFFF80AB, 0xFFFCE4EC, 0xFFF06292, 0xFF880E4F),
        build("sage_forest", "Sage Forest", 0xFF3B693E, 0xFFA2D59E, 0xFFE8F5E9, 0xFF4CAF50, 0xFF1B5E20),
        build("midnight_indigo", "Midnight Indigo", 0xFF3949AB, 0xFF9FA8DA, 0xFFE8EAF6, 0xFF5C6BC0, 0xFF1A237E),
    )

    fun getById(id: String): ThemePalette {
        val mapped = when (id) {
            "ocean_periwinkle", "electric_cyan" -> "sky_blue"
            "warm_amber" -> "rich_gold"
            "lavender_plum" -> "bubblegum_pink"
            "twilight_iris" -> "royal_amethyst"
            "aqua_marine" -> "aqua_turquoise"
            else -> id
        }
        return all.firstOrNull { it.id == mapped } ?: all.first()
    }
}
