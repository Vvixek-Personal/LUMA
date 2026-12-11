package com.agon.app.ui.editor

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class LumiAiFeatureId {
    AutoEnhance,
    SmartBalance,
    ShadowDetailFix,
    BackgroundRemoval,
    ObjectRemoval,
    SkyEnhancement,
}

data class LumiAiCapability(
    val id: LumiAiFeatureId,
    val title: String,
    val subtitle: String,
    val isSupportedOnDevice: Boolean,
    val statusNote: String? = null,
)

data class LumiAiAnalysisReport(
    val exposureDelta: Float,
    val contrastDelta: Float,
    val shadowDelta: Float,
    val highlightDelta: Float,
    val tempDelta: Float,
    val tintDelta: Float,
    val saturationDelta: Float,
    val clarityDelta: Float,
    val summary: String,
)

/**
 * Modular LumiAI engine.
 * - Tone, exposure, dynamic range, and white-balance actions run deterministically on-device
 *   via RGB & luminance histogram analysis (zero silent uploads, zero fake random values).
 * - Semantic segmentation/inpainting capabilities (Background Removal, Object Removal,
 *   Sky Enhancement) are exposed transparently with explicit integration boundaries so an
 *   on-device ML or consented cloud model can plug in without restructuring the UI.
 */
object LumiAiEngine {

    val capabilities: List<LumiAiCapability> = listOf(
        LumiAiCapability(
            id = LumiAiFeatureId.AutoEnhance,
            title = "Auto enhance",
            subtitle = "On-device histogram exposure, contrast & color balance",
            isSupportedOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.SmartBalance,
            title = "White balance",
            subtitle = "Gray-world color cast & vibrance correction",
            isSupportedOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.ShadowDetailFix,
            title = "Shadow & clarity",
            subtitle = "Recover crushed darks & restore micro-contrast",
            isSupportedOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.BackgroundRemoval,
            title = "Background remove",
            subtitle = "Requires bundled subject segmentation model",
            isSupportedOnDevice = false,
            statusNote = "Segmentation model not bundled in this offline build",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.ObjectRemoval,
            title = "Object removal",
            subtitle = "Use Retouch → Object brush for manual local healing",
            isSupportedOnDevice = false,
            statusNote = "Generative inpainting model not bundled; use Retouch brush",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.SkyEnhancement,
            title = "Sky enhancement",
            subtitle = "Requires sky segmentation mask model",
            isSupportedOnDevice = false,
            statusNote = "Sky segmentation model not bundled in this offline build",
        ),
    )

    suspend fun analyzeAndCompute(
        bitmap: Bitmap,
        feature: LumiAiFeatureId,
    ): LumiAiAnalysisReport = withContext(Dispatchers.Default) {
        val stepX = max(1, bitmap.width / 120)
        val stepY = max(1, bitmap.height / 120)
        val hist = IntArray(256)
        var totalSamples = 0L
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumSat = 0f
        var darkCount = 0L
        var brightCount = 0L

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val c = bitmap.getPixel(x, y)
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val luma = ((77 * r + 150 * g + 29 * b) ushr 8).coerceIn(0, 255)
                hist[luma]++
                sumR += r
                sumG += g
                sumB += b
                val mx = max(r, max(g, b))
                val mn = min(r, min(g, b))
                if (mx > 0) sumSat += (mx - mn).toFloat() / mx.toFloat()
                if (luma < 48) darkCount++
                if (luma > 224) brightCount++
                totalSamples++
                x += stepX
            }
            y += stepY
        }

        if (totalSamples == 0L) {
            return@withContext LumiAiAnalysisReport(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, "No pixels sampled")
        }

        val p5 = percentile(hist, totalSamples, 0.05f)
        val p50 = percentile(hist, totalSamples, 0.50f)
        val p95 = percentile(hist, totalSamples, 0.95f)
        val dynamicSpread = (p95 - p5).coerceAtLeast(1)

        val avgR = sumR.toFloat() / totalSamples
        val avgG = sumG.toFloat() / totalSamples
        val avgB = sumB.toFloat() / totalSamples
        val avgGray = (avgR + avgG + avgB) / 3f
        val meanSat = sumSat / totalSamples

        val targetMid = 122f
        val exposure = ((targetMid - p50) / 170f).coerceIn(-0.32f, 0.35f)
        val contrast = ((185f - dynamicSpread) / 260f).coerceIn(-0.10f, 0.28f)
        val shadowRatio = darkCount.toFloat() / totalSamples
        val highlightRatio = brightCount.toFloat() / totalSamples
        val shadows = if (shadowRatio > 0.22f) (shadowRatio * 0.7f).coerceAtMost(0.38f) else 0.08f
        val highlights = if (highlightRatio > 0.14f) -(highlightRatio * 0.8f).coerceAtMost(0.35f) else -0.06f

        val temp = ((avgB - avgR) / max(40f, avgGray) * 0.42f).coerceIn(-0.25f, 0.25f)
        val tint = ((avgG - (avgR + avgB) * 0.5f) / max(40f, avgGray) * 0.35f).coerceIn(-0.18f, 0.18f)
        val satBoost = ((0.36f - meanSat) * 0.55f).coerceIn(-0.08f, 0.24f)
        val clarity = if (dynamicSpread < 160) 0.18f else 0.10f

        when (feature) {
            LumiAiFeatureId.AutoEnhance -> LumiAiAnalysisReport(
                exposureDelta = exposure,
                contrastDelta = contrast,
                shadowDelta = shadows,
                highlightDelta = highlights,
                tempDelta = temp,
                tintDelta = tint,
                saturationDelta = satBoost,
                clarityDelta = clarity,
                summary = "Balanced exposure (${formatSigned(exposure)}), contrast (${formatSigned(contrast)}), and tone",
            )
            LumiAiFeatureId.SmartBalance -> LumiAiAnalysisReport(
                exposureDelta = 0f,
                contrastDelta = 0.04f,
                shadowDelta = 0f,
                highlightDelta = 0f,
                tempDelta = temp,
                tintDelta = tint,
                saturationDelta = max(0f, satBoost * 0.6f),
                clarityDelta = 0f,
                summary = "Neutralized color cast (Temp ${formatSigned(temp)}, Tint ${formatSigned(tint)})",
            )
            LumiAiFeatureId.ShadowDetailFix -> LumiAiAnalysisReport(
                exposureDelta = if (exposure > 0.1f) exposure * 0.5f else 0f,
                contrastDelta = max(0.06f, contrast * 0.5f),
                shadowDelta = max(0.18f, shadows),
                highlightDelta = min(-0.08f, highlights),
                tempDelta = 0f,
                tintDelta = 0f,
                saturationDelta = 0.04f,
                clarityDelta = max(0.18f, clarity),
                summary = "Lifted shadows (${formatSigned(max(0.18f, shadows))}) and boosted clarity",
            )
            else -> LumiAiAnalysisReport(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, "Model required")
        }
    }

    private fun percentile(hist: IntArray, total: Long, p: Float): Int {
        val target = (total * p).toLong()
        var acc = 0L
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }

    private fun formatSigned(v: Float): String {
        val pct = (v * 100f).toInt()
        return if (abs(pct) == 0) "0" else if (pct > 0) "+$pct" else "$pct"
    }
}
