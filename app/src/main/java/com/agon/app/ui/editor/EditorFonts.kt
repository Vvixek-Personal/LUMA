package com.agon.app.ui.editor

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.agon.app.R
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shared palette swatches and exact bundled-font mapping used identically by
 * the live Compose canvas preview and ImageProcessor bitmap export.
 */
object EditorFonts {

    val paletteColors: List<Int> = listOf(
        0xFFFFFFFF.toInt(),
        0xFF101114.toInt(),
        0xFFFF5A5F.toInt(),
        0xFFFFB400.toInt(),
        0xFFFFE066.toInt(),
        0xFF00C48C.toInt(),
        0xFF3897F0.toInt(),
        0xFF00E5FF.toInt(),
        0xFFA77BFF.toInt(),
        0xFFFF3CAC.toInt(),
        0xFFFF85C0.toInt(),
        0xFFB8C1CC.toInt(),
    )

    private val composeFamilyCache = mutableMapOf<TextFontOption, FontFamily>()
    private val typefaceCache = mutableMapOf<TextFontOption, Typeface>()

    @FontRes
    fun fontResId(option: TextFontOption): Int = when (option) {
        TextFontOption.Inter -> R.font.inter
        TextFontOption.PlusJakartaSans -> R.font.plus_jakarta_sans
        TextFontOption.Montserrat -> R.font.montserrat
        TextFontOption.SpaceGrotesk -> R.font.space_grotesk
        TextFontOption.PlayfairDisplay -> R.font.playfair_display
        TextFontOption.Lora -> R.font.lora
        TextFontOption.DMSerifDisplay -> R.font.dm_serif_display
        TextFontOption.BebasNeue -> R.font.bebas_neue
        TextFontOption.Oswald -> R.font.oswald
        TextFontOption.Pacifico -> R.font.pacifico
        TextFontOption.JetBrainsMono -> R.font.jetbrains_mono
    }

    fun composeFontFamily(option: TextFontOption): FontFamily =
        composeFamilyCache.getOrPut(option) {
            FontFamily(Font(resId = fontResId(option)))
        }

    fun composeFontWeight(weight: TextWeightOption): FontWeight = when (weight) {
        TextWeightOption.Regular -> FontWeight.Normal
        TextWeightOption.Medium -> FontWeight.Medium
        TextWeightOption.SemiBold -> FontWeight.SemiBold
        TextWeightOption.Bold -> FontWeight.Bold
    }

    fun androidTypeface(
        context: Context,
        option: TextFontOption,
    ): Typeface {
        val base = typefaceCache.getOrPut(option) {
            ResourcesCompat.getFont(context, fontResId(option)) ?: when (option) {
                TextFontOption.PlayfairDisplay,
                TextFontOption.Lora,
                TextFontOption.DMSerifDisplay,
                -> Typeface.SERIF
                TextFontOption.JetBrainsMono -> Typeface.MONOSPACE
                else -> Typeface.SANS_SERIF
            }
        }
        return base
    }

    fun applyTransform(text: String, transform: TextTransformOption): String = when (transform) {
        TextTransformOption.Original -> text
        TextTransformOption.Uppercase -> text.uppercase(Locale.getDefault())
        TextTransformOption.Lowercase -> text.lowercase(Locale.getDefault())
    }

    fun argbWithAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
        return (a shl 24) or (argb and 0x00FFFFFF)
    }
}
