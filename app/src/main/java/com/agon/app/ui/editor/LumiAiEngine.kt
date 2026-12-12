package com.agon.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class LumiAiFeatureId {
    AutoEnhance,
    SmartBalance,
    ShadowDetailFix,
    BackgroundRemoval,
    ObjectRemoval,
    BackgroundReplacement,
    SkyEnhancement,
    AiRetouch,
    GenerativeEdit,
}

data class LumiAiCapability(
    val id: LumiAiFeatureId,
    val title: String,
    val subtitle: String,
    val isLocalOnDevice: Boolean,
    val requiresPrompt: Boolean = false,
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

// ---------------------------------------------------------------------------
// Remote API-Ready Provider Architecture (No hardcoded keys, URLs, or models)
// ---------------------------------------------------------------------------

enum class LumiAiAuthType {
    None,
    BearerToken,
    ApiKeyHeader,
    CustomHeader,
}

enum class LumiAiUploadStrategy {
    MultipartImage,
    Base64Json,
    SignedUploadUrl,
}

/**
 * Configuration boundary for plugging in your own external LumiAI API provider.
 * Supply your endpoint, model ID, auth strategy, and runtime key callback from a
 * secure source (never hardcode secrets in source files).
 */
data class LumiAiProviderConfig(
    val baseUrl: String = "",
    val authType: LumiAiAuthType = LumiAiAuthType.BearerToken,
    val authHeaderName: String = "Authorization",
    val apiKeyProvider: () -> String? = { null },
    val modelId: String = "",
    val uploadStrategy: LumiAiUploadStrategy = LumiAiUploadStrategy.MultipartImage,
    val timeoutMs: Long = 45_000L,
    val maxUploadSidePx: Int = 1536,
    val uploadJpegQuality: Int = 90,
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() &&
            modelId.isNotBlank() &&
            (authType == LumiAiAuthType.None || !apiKeyProvider().isNullOrBlank())
}

data class LumiAiRequest(
    val requestId: String = UUID.randomUUID().toString(),
    val feature: LumiAiFeatureId,
    val prompt: String = "",
    val imageBytes: ByteArray,
    val mimeType: String = "image/jpeg",
    val width: Int,
    val height: Int,
    val maskBytes: ByteArray? = null,
)

data class LumiAiResponse(
    val requestId: String,
    val outputImageBytes: ByteArray? = null,
    val summary: String,
    val suggestedAdjustments: LumiAiAnalysisReport? = null,
)

sealed interface LumiAiProcessingState {
    data object Idle : LumiAiProcessingState
    data class Waiting(val feature: LumiAiFeatureId) : LumiAiProcessingState
    data class PreparingImage(val feature: LumiAiFeatureId) : LumiAiProcessingState
    data class Uploading(val feature: LumiAiFeatureId, val progress: Float? = null) : LumiAiProcessingState
    data class Processing(val feature: LumiAiFeatureId, val detail: String = "Processing with provider…") : LumiAiProcessingState
    data class DownloadingResult(val feature: LumiAiFeatureId) : LumiAiProcessingState
    data class Completed(
        val feature: LumiAiFeatureId,
        val summary: String,
        val previewBitmap: Bitmap? = null,
        val savedResultPath: String? = null,
        val adjustmentReport: LumiAiAnalysisReport? = null,
    ) : LumiAiProcessingState

    data class Failed(
        val feature: LumiAiFeatureId,
        val message: String,
        val isConfigurationIssue: Boolean = false,
    ) : LumiAiProcessingState

    data class Cancelled(val feature: LumiAiFeatureId) : LumiAiProcessingState
}

/**
 * Pluggable interface for remote image-editing providers.
 * Implement [execute] using your HTTP client (Ktor/OkHttp/Retrofit) and request/response
 * adapters matching your chosen API provider, then register it in [LumiAiEngine.activeProvider].
 */
interface LumiAiProvider {
    val config: LumiAiProviderConfig
    val providerDisplayName: String

    val isConfigured: Boolean
        get() = config.isConfigured

    suspend fun execute(
        request: LumiAiRequest,
        onStateChanged: (LumiAiProcessingState) -> Unit,
    ): Result<LumiAiResponse>
}

class UnconfiguredLumiAiProvider(
    override val config: LumiAiProviderConfig = LumiAiProviderConfig(),
) : LumiAiProvider {
    override val providerDisplayName: String = "No provider configured"

    override suspend fun execute(
        request: LumiAiRequest,
        onStateChanged: (LumiAiProcessingState) -> Unit,
    ): Result<LumiAiResponse> {
        return Result.failure(
            IllegalStateException(
                "No LumiAI API provider is configured yet. Plug in your LumiAiProviderConfig " +
                    "(baseUrl, auth strategy, apiKeyProvider, modelId) to enable cloud edits.",
            ),
        )
    }
}

/**
 * Deterministic on-device luminance & RGB histogram analyzer.
 * Runs locally with zero network calls or uploads.
 */
object LocalImageAnalyzer {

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
                summary = "Local tone balance: Exp ${formatSigned(exposure)}, Contrast ${formatSigned(contrast)}",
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
                summary = "Local white balance: Temp ${formatSigned(temp)}, Tint ${formatSigned(tint)}",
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
                summary = "Local recovery: Shadows ${formatSigned(max(0.18f, shadows))}, Clarity +${(max(0.18f, clarity) * 100f).toInt()}",
            )
            else -> LumiAiAnalysisReport(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, "Cloud API provider required")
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

/**
 * Facade combining local histogram analysis with the pluggable [LumiAiProvider] boundary.
 */
object LumiAiEngine {

    /** Replace this with your concrete API provider implementation at app initialization. */
    @Volatile
    var activeProvider: LumiAiProvider = UnconfiguredLumiAiProvider()

    val capabilities: List<LumiAiCapability> = listOf(
        LumiAiCapability(
            id = LumiAiFeatureId.AutoEnhance,
            title = "Auto Enhance",
            subtitle = "On-device exposure, contrast & color balance",
            isLocalOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.SmartBalance,
            title = "White Balance",
            subtitle = "On-device gray-world cast correction",
            isLocalOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.ShadowDetailFix,
            title = "Shadow Recovery",
            subtitle = "On-device crushed shadow & clarity lift",
            isLocalOnDevice = true,
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.BackgroundRemoval,
            title = "Background Removal",
            subtitle = "Cut out subject via configured API provider",
            isLocalOnDevice = false,
            statusNote = "Connect your LumiAiProvider to process subject cutouts.",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.ObjectRemoval,
            title = "Object Removal",
            subtitle = "Erase distractions via API or local Retouch brush",
            isLocalOnDevice = false,
            requiresPrompt = true,
            statusNote = "Connect your LumiAiProvider for AI fill, or use Retouch → Object locally.",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.BackgroundReplacement,
            title = "Background Replace",
            subtitle = "Describe a new scene via configured API provider",
            isLocalOnDevice = false,
            requiresPrompt = true,
            statusNote = "Connect your LumiAiProvider to generate replacement backgrounds.",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.SkyEnhancement,
            title = "Sky Enhancement",
            subtitle = "Enhance or replace skies via API provider",
            isLocalOnDevice = false,
            requiresPrompt = true,
            statusNote = "Connect your LumiAiProvider for sky segmentation & enhancement.",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.AiRetouch,
            title = "AI Retouch",
            subtitle = "Portrait cleanup & lighting via API provider",
            isLocalOnDevice = false,
            requiresPrompt = true,
            statusNote = "Connect your LumiAiProvider for cloud portrait retouching.",
        ),
        LumiAiCapability(
            id = LumiAiFeatureId.GenerativeEdit,
            title = "Generative Edit",
            subtitle = "Natural-language photo edits via API provider",
            isLocalOnDevice = false,
            requiresPrompt = true,
            statusNote = "Connect your LumiAiProvider to run prompt-guided image edits.",
        ),
    )

    suspend fun prepareUploadBytes(
        bitmap: Bitmap,
        maxSidePx: Int,
        jpegQuality: Int,
    ): Pair<ByteArray, Pair<Int, Int>> = withContext(Dispatchers.Default) {
        val longSide = max(bitmap.width, bitmap.height)
        val working = if (longSide > maxSidePx && maxSidePx > 0) {
            val scale = maxSidePx.toFloat() / longSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        working.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(60, 100), out)
        val dims = working.width to working.height
        if (working !== bitmap) working.recycle()
        out.toByteArray() to dims
    }

    suspend fun saveResultBitmap(
        context: Context,
        imageBytes: ByteArray,
    ): Pair<Bitmap, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return@runCatching null
            val dir = File(context.cacheDir, "lumi_ai_results").apply { mkdirs() }
            val file = File(dir, "lumi_ai_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { stream ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bmp to file.absolutePath
        }.getOrNull()
    }

    fun cleanupTempResults(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "lumi_ai_results")
            if (dir.exists()) dir.deleteRecursively()
        }
    }
}
