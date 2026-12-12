package com.agon.app.ui.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object ImageProcessor {

    suspend fun loadSourceMeta(context: Context, uri: Uri): SourceImageMeta? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            SourceImageMeta(
                width = bounds.outWidth,
                height = bounds.outHeight,
                exifOrientation = orientation,
            )
        }.getOrNull()
    }

    suspend fun decodeOrientedBitmap(
        context: Context,
        uri: Uri,
        maxSidePx: Int?,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val meta = loadSourceMeta(context, uri)
            val sampleSize = if (meta != null && maxSidePx != null && maxSidePx > 0) {
                var s = 1
                var longSide = max(meta.width, meta.height)
                while (longSide / 2 >= maxSidePx) {
                    s *= 2
                    longSide /= 2
                }
                s
            } else {
                1
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null

            val oriented = applyExifOrientation(raw, meta?.exifOrientation ?: ExifInterface.ORIENTATION_NORMAL)
            if (oriented !== raw) raw.recycle()

            if (maxSidePx != null && maxSidePx > 0) {
                val longSide = max(oriented.width, oriented.height)
                if (longSide > maxSidePx) {
                    val scale = maxSidePx.toFloat() / longSide.toFloat()
                    val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
                    if (scaled !== oriented) oriented.recycle()
                    return@runCatching scaled
                }
            }
            oriented
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.postRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.postRotate(270f)
                m.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    fun renderRecipe(
        source: Bitmap,
        recipe: EditRecipe,
        applyCrop: Boolean = true,
        includeOverlays: Boolean = true,
        context: Context? = null,
    ): Bitmap {
        // 0. Optional non-destructive AI result base image (only when present on disk)
        val aiBase = recipe.aiResultPath?.let { path ->
            runCatching {
                val f = java.io.File(path)
                if (f.exists()) BitmapFactory.decodeFile(path) else null
            }.getOrNull()
        }
        val effectiveSource = aiBase ?: source

        // 1. Geometry: rotate, flip, straighten, and crop
        var working = applyGeometry(effectiveSource, recipe.geometry, applyCrop)
        if (aiBase != null && working !== aiBase) {
            aiBase.recycle()
        }

        // 2. Retouch local strokes (spot heal / blemish / object erase / red eye)
        if (recipe.retouchStrokes.isNotEmpty()) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applyRetouchStrokes(working, recipe.retouchStrokes)
        }

        // 3. Combined Filter Preset + Color Adjustments
        val preset = EditorPresets.findById(recipe.filterId)
        val combined = combineAdjustments(preset, recipe.filterIntensity, recipe.adjustments)
        val hasMatrix = preset != null || !combined.isDefault()
        if (hasMatrix) {
            val filtered = applyColorMatrix(
                src = working,
                adj = combined,
                preset = preset,
                presetIntensity = recipe.filterIntensity,
            )
            if (filtered !== working && working !== source) working.recycle()
            working = filtered
        }

        // 4. Tone curve & clarity/smoothing/sharpen pass
        val hasTonePass = abs(combined.highlights) > 0.005f ||
            abs(combined.shadows) > 0.005f ||
            abs(combined.whites) > 0.005f ||
            abs(combined.blacks) > 0.005f
        if (hasTonePass) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applyTonePass(working, combined)
        }

        if (recipe.skinSmoothIntensity > 0.005f) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applySkinSmooth(working, recipe.skinSmoothIntensity)
        }

        val totalSharpen = (combined.sharpness + combined.clarity * 0.7f + recipe.retouchSharpenIntensity).coerceIn(0f, 1.5f)
        if (totalSharpen > 0.01f) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applyUnsharpMask(working, totalSharpen)
        }

        // 5. Blur (global Gaussian or selective brush blur)
        if (!recipe.blur.isDefault()) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applyBlur(working, recipe.blur)
        }

        // 6. Freehand Draw strokes
        if (recipe.drawStrokes.isNotEmpty()) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            applyDrawStrokes(working, recipe.drawStrokes)
        }

        // 7. Vignette & Film Grain
        if (combined.vignette > 0.005f || combined.grain > 0.005f) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            if (combined.vignette > 0.005f) applyVignette(working, combined.vignette)
            if (combined.grain > 0.005f) applyGrain(working, combined.grain)
        }

        // 8. Stickers & Text layers (baked during export or non-interactive render)
        if (includeOverlays && (recipe.stickerLayers.isNotEmpty() || recipe.textLayers.isNotEmpty())) {
            val mutable = ensureMutable(working)
            if (mutable !== working && working !== source) working.recycle()
            working = mutable
            val canvas = Canvas(working)
            recipe.stickerLayers.forEach { drawStickerOnCanvas(canvas, working.width.toFloat(), working.height.toFloat(), it) }
            recipe.textLayers.forEach { drawTextOnCanvas(context, canvas, working.width.toFloat(), working.height.toFloat(), it) }
        }

        // 9. Frame border
        if (!recipe.frame.isDefault()) {
            val framed = applyFrame(working, recipe.frame)
            if (framed !== working && working !== source) working.recycle()
            working = framed
        }

        if (working === source) {
            working = source.copy(Bitmap.Config.ARGB_8888, false)
        }
        return working
    }

    private fun ensureMutable(bmp: Bitmap): Bitmap {
        return if (bmp.isMutable && bmp.config == Bitmap.Config.ARGB_8888) {
            bmp
        } else {
            bmp.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private fun applyGeometry(source: Bitmap, geo: GeometryEdit, applyCrop: Boolean): Bitmap {
        var current = source
        val rot = ((geo.rotationDegrees % 360) + 360) % 360
        val hasTransform = rot != 0 || geo.flipHorizontal || geo.flipVertical || abs(geo.straightenDegrees) >= 0.05f
        if (hasTransform) {
            val matrix = Matrix()
            if (geo.flipHorizontal || geo.flipVertical) {
                matrix.postScale(
                    if (geo.flipHorizontal) -1f else 1f,
                    if (geo.flipVertical) -1f else 1f,
                )
            }
            if (rot != 0) {
                matrix.postRotate(rot.toFloat())
            }
            val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            if (current !== source) current.recycle()
            current = rotated

            if (abs(geo.straightenDegrees) >= 0.05f) {
                val rad = Math.toRadians(abs(geo.straightenDegrees).toDouble())
                val w = current.width.toFloat()
                val h = current.height.toFloat()
                val aspect = max(w / h, h / w)
                val zoomScale = (cos(rad) + sin(rad) * aspect).toFloat().coerceAtLeast(1f)
                val out = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.translate(w / 2f, h / 2f)
                canvas.rotate(geo.straightenDegrees)
                canvas.scale(zoomScale, zoomScale)
                canvas.translate(-w / 2f, -h / 2f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(current, 0f, 0f, paint)
                if (current !== source) current.recycle()
                current = out
            }
        }

        if (applyCrop && !geo.cropRect.isFull) {
            val rect = geo.cropRect
            val x = (rect.left * current.width).roundToInt().coerceIn(0, max(0, current.width - 2))
            val y = (rect.top * current.height).roundToInt().coerceIn(0, max(0, current.height - 2))
            val cw = (rect.width * current.width).roundToInt().coerceIn(1, current.width - x)
            val ch = (rect.height * current.height).roundToInt().coerceIn(1, current.height - y)
            val cropped = Bitmap.createBitmap(current, x, y, cw, ch)
            if (current !== source) current.recycle()
            current = cropped
        }
        return current
    }

    private fun combineAdjustments(
        preset: FilterPreset?,
        intensity: Float,
        manual: ColorAdjustments,
    ): ColorAdjustments {
        if (preset == null || intensity <= 0.001f) return manual
        val p = preset.adjustments
        val k = intensity.coerceIn(0f, 1f)
        return ColorAdjustments(
            exposure = (manual.exposure + p.exposure * k).coerceIn(-1f, 1f),
            brightness = (manual.brightness + p.brightness * k).coerceIn(-1f, 1f),
            contrast = (manual.contrast + p.contrast * k).coerceIn(-1f, 1f),
            saturation = (manual.saturation + p.saturation * k).coerceIn(-1f, 1f),
            temperature = (manual.temperature + p.temperature * k).coerceIn(-1f, 1f),
            tint = (manual.tint + p.tint * k).coerceIn(-1f, 1f),
            highlights = (manual.highlights + p.highlights * k).coerceIn(-1f, 1f),
            shadows = (manual.shadows + p.shadows * k).coerceIn(-1f, 1f),
            whites = (manual.whites + p.whites * k).coerceIn(-1f, 1f),
            blacks = (manual.blacks + p.blacks * k).coerceIn(-1f, 1f),
            fade = (manual.fade + p.fade * k).coerceIn(0f, 1f),
            sharpness = (manual.sharpness + p.sharpness * k).coerceIn(0f, 1f),
            clarity = (manual.clarity + p.clarity * k).coerceIn(0f, 1f),
            vignette = (manual.vignette + p.vignette * k).coerceIn(0f, 1f),
            grain = (manual.grain + p.grain * k).coerceIn(0f, 1f),
        )
    }

    private fun applyColorMatrix(
        src: Bitmap,
        adj: ColorAdjustments,
        preset: FilterPreset?,
        presetIntensity: Float,
    ): Bitmap {
        val cm = ColorMatrix()

        // Exposure (gain multiplier)
        if (abs(adj.exposure) > 0.005f) {
            val gain = 2f.pow(adj.exposure * 1.35f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        gain, 0f, 0f, 0f, 0f,
                        0f, gain, 0f, 0f, 0f,
                        0f, 0f, gain, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        // Saturation
        if (abs(adj.saturation) > 0.005f) {
            val sat = (1f + adj.saturation).coerceIn(0f, 2f)
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            cm.postConcat(satMatrix)
        }

        // Temperature & Tint + Preset channel bias
        val k = if (preset != null) presetIntensity.coerceIn(0f, 1f) else 0f
        val rScale = (1f + adj.temperature * 0.22f) * (1f + ((preset?.redScale ?: 1f) - 1f) * k)
        val gScale = (1f - adj.tint * 0.16f) * (1f + ((preset?.greenScale ?: 1f) - 1f) * k)
        val bScale = (1f - adj.temperature * 0.22f) * (1f + ((preset?.blueScale ?: 1f) - 1f) * k)

        val contrastScale = (1f + adj.contrast * 0.55f).coerceIn(0.35f, 1.85f)
        val contrastTranslate = 128f * (1f - contrastScale)
        val brightOffset = adj.brightness * 68f
        val fadeAmount = adj.fade * 36f
        val fadeScale = 1f - adj.fade * 0.14f

        val rOff = contrastTranslate + brightOffset + fadeAmount + (preset?.redOffset ?: 0f) * k
        val gOff = contrastTranslate + brightOffset + fadeAmount + (preset?.greenOffset ?: 0f) * k
        val bOff = contrastTranslate + brightOffset + fadeAmount + (preset?.blueOffset ?: 0f) * k

        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    rScale * contrastScale * fadeScale, 0f, 0f, 0f, rOff,
                    0f, gScale * contrastScale * fadeScale, 0f, 0f, gOff,
                    0f, 0f, bScale * contrastScale * fadeScale, 0f, bOff,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )

        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun applyTonePass(bmp: Bitmap, adj: ColorAdjustments) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val hi = adj.highlights * 58f
        val sh = adj.shadows * 58f
        val wh = adj.whites * 44f
        val bl = adj.blacks * 44f

        // 256-entry precomputed tone offset LUT by luminance
        val lut = FloatArray(256) { i ->
            val l = i / 255f
            val hiWeight = l * l
            val shWeight = (1f - l) * (1f - l)
            val whWeight = if (l > 0.6f) ((l - 0.6f) / 0.4f).pow(1.4f) else 0f
            val blWeight = if (l < 0.4f) ((0.4f - l) / 0.4f).pow(1.4f) else 0f
            hi * hiWeight + sh * shWeight + wh * whWeight + bl * blWeight
        }

        for (idx in pixels.indices) {
            val c = pixels[idx]
            val a = c ushr 24
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val luma = ((77 * r + 150 * g + 29 * b) ushr 8).coerceIn(0, 255)
            val delta = lut[luma].roundToInt()
            if (delta != 0) {
                val nr = (r + delta).coerceIn(0, 255)
                val ng = (g + delta).coerceIn(0, 255)
                val nb = (b + delta).coerceIn(0, 255)
                pixels[idx] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applySkinSmooth(bmp: Bitmap, intensity: Float) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val blurred = stackBlurCopy(bmp, radius = (max(w, h) * 0.008f).roundToInt().coerceIn(2, 10))
        val blurPixels = IntArray(w * h)
        blurred.getPixels(blurPixels, 0, w, 0, 0, w, h)
        blurred.recycle()

        val alpha = intensity.coerceIn(0f, 1f) * 0.72f
        for (i in pixels.indices) {
            val orig = pixels[i]
            val blr = blurPixels[i]
            val r1 = (orig ushr 16) and 0xFF
            val g1 = (orig ushr 8) and 0xFF
            val b1 = orig and 0xFF

            val r2 = (blr ushr 16) and 0xFF
            val g2 = (blr ushr 8) and 0xFF
            val b2 = blr and 0xFF

            // Preserve sharp edges (eyes/hair/contours) via local luminance diff threshold
            val diff = (abs(r1 - r2) + abs(g1 - g2) + abs(b1 - b2)) / 3f
            val edgePreservation = (1f - (diff / 34f)).coerceIn(0f, 1f)
            val blend = alpha * edgePreservation

            val nr = (r1 + (r2 - r1) * blend).roundToInt().coerceIn(0, 255)
            val ng = (g1 + (g2 - g1) * blend).roundToInt().coerceIn(0, 255)
            val nb = (b1 + (b2 - b1) * blend).roundToInt().coerceIn(0, 255)
            pixels[i] = (orig and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applyUnsharpMask(bmp: Bitmap, amount: Float) {
        val w = bmp.width
        val h = bmp.height
        val orig = IntArray(w * h)
        bmp.getPixels(orig, 0, w, 0, 0, w, h)

        val blurred = stackBlurCopy(bmp, radius = 2)
        val blr = IntArray(w * h)
        blurred.getPixels(blr, 0, w, 0, 0, w, h)
        blurred.recycle()

        val strength = amount.coerceIn(0f, 1.5f) * 1.15f
        for (i in orig.indices) {
            val c = orig[i]
            val bc = blr[i]
            val r1 = (c ushr 16) and 0xFF
            val g1 = (c ushr 8) and 0xFF
            val b1 = c and 0xFF

            val r2 = (bc ushr 16) and 0xFF
            val g2 = (bc ushr 8) and 0xFF
            val b2 = bc and 0xFF

            val nr = (r1 + ((r1 - r2) * strength)).roundToInt().coerceIn(0, 255)
            val ng = (g1 + ((g1 - g2) * strength)).roundToInt().coerceIn(0, 255)
            val nb = (b1 + ((b1 - b2) * strength)).roundToInt().coerceIn(0, 255)
            orig[i] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
        }
        bmp.setPixels(orig, 0, w, 0, 0, w, h)
    }

    private fun applyRetouchStrokes(bmp: Bitmap, strokes: List<RetouchStroke>) {
        val w = bmp.width
        val h = bmp.height
        val minDim = min(w, h).toFloat()
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        for (stroke in strokes) {
            val rPx = (stroke.radiusNorm * minDim).roundToInt().coerceIn(4, 180)
            val outerRing = (rPx * 1.45f).roundToInt().coerceAtLeast(rPx + 3)
            val feather = stroke.feather.coerceIn(0.15f, 1f)
            val strength = stroke.strength.coerceIn(0.1f, 1f)

            for (pt in stroke.points) {
                val cx = (pt.x * w).roundToInt().coerceIn(0, w - 1)
                val cy = (pt.y * h).roundToInt().coerceIn(0, h - 1)
                val x0 = max(0, cx - rPx)
                val x1 = min(w - 1, cx + rPx)
                val y0 = max(0, cy - rPx)
                val y1 = min(h - 1, cy + rPx)

                if (stroke.type == RetouchToolType.RedEye) {
                    for (y in y0..y1) {
                        val dy = (y - cy).toFloat()
                        for (x in x0..x1) {
                            val dx = (x - cx).toFloat()
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist > rPx) continue
                            val idx = y * w + x
                            val c = pixels[idx]
                            val r = (c ushr 16) and 0xFF
                            val g = (c ushr 8) and 0xFF
                            val b = c and 0xFF
                            if (r > 55 && r > g * 1.38f && r > b * 1.38f) {
                                val falloff = (1f - (dist / rPx).pow(1.4f / feather)).coerceIn(0f, 1f) * strength
                                val targetR = ((g + b) * 0.42f).roundToInt().coerceIn(0, 255)
                                val nr = (r + (targetR - r) * falloff).roundToInt().coerceIn(0, 255)
                                val ng = (g * (1f - falloff * 0.15f)).roundToInt().coerceIn(0, 255)
                                val nb = (b * (1f - falloff * 0.15f)).roundToInt().coerceIn(0, 255)
                                pixels[idx] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
                            }
                        }
                    }
                } else {
                    // Spot Heal / Blemish / Object Erase: sample clean perimeter ring outside radius
                    var sumR = 0
                    var sumG = 0
                    var sumB = 0
                    var count = 0
                    val ringStep = max(1, outerRing / 6)
                    for (angleDeg in 0 until 360 step 20) {
                        val rad = Math.toRadians(angleDeg.toDouble())
                        val sx = (cx + cos(rad) * outerRing).roundToInt().coerceIn(0, w - 1)
                        val sy = (cy + sin(rad) * outerRing).roundToInt().coerceIn(0, h - 1)
                        val sc = pixels[sy * w + sx]
                        sumR += (sc ushr 16) and 0xFF
                        sumG += (sc ushr 8) and 0xFF
                        sumB += sc and 0xFF
                        count++
                    }
                    if (count == 0) continue
                    val avgR = sumR / count
                    val avgG = sumG / count
                    val avgB = sumB / count

                    for (y in y0..y1) {
                        val dy = (y - cy).toFloat()
                        for (x in x0..x1) {
                            val dx = (x - cx).toFloat()
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist > rPx) continue

                            // Sample opposing perimeter point so gradient/skin texture carries across cleanly
                            val normDist = dist / rPx
                            val falloff = (1f - normDist.pow(1f + (1f - feather) * 2f)).coerceIn(0f, 1f) * strength
                            val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble())
                            val px = (cx + cos(angle) * outerRing).roundToInt().coerceIn(0, w - 1)
                            val py = (cy + sin(angle) * outerRing).roundToInt().coerceIn(0, h - 1)
                            val ringPixel = pixels[py * w + px]
                            val rr = ((ringPixel ushr 16) and 0xFF) * 0.55f + avgR * 0.45f
                            val rg = ((ringPixel ushr 8) and 0xFF) * 0.55f + avgG * 0.45f
                            val rb = (ringPixel and 0xFF) * 0.55f + avgB * 0.45f

                            val idx = y * w + x
                            val c = pixels[idx]
                            val r = (c ushr 16) and 0xFF
                            val g = (c ushr 8) and 0xFF
                            val b = c and 0xFF
                            val nr = (r + (rr - r) * falloff).roundToInt().coerceIn(0, 255)
                            val ng = (g + (rg - g) * falloff).roundToInt().coerceIn(0, 255)
                            val nb = (b + (rb - b) * falloff).roundToInt().coerceIn(0, 255)
                            pixels[idx] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
                        }
                    }
                    // Tiny unused variable guard
                    if (ringStep < 0) continue
                }
            }
        }

        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applyBlur(bmp: Bitmap, blur: BlurEdit) {
        val w = bmp.width
        val h = bmp.height
        val minDim = min(w, h).toFloat()

        if (blur.globalStrength > 0.005f) {
            val radius = (blur.globalStrength * max(w, h) * 0.025f).roundToInt().coerceIn(2, 32)
            val blurred = stackBlurCopy(bmp, radius)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (blur.globalStrength.coerceIn(0f, 1f) * 255f).roundToInt()
            }
            canvas.drawBitmap(blurred, 0f, 0f, paint)
            blurred.recycle()
        }

        if (blur.strokes.isNotEmpty()) {
            val maxStr = blur.strokes.maxOf { it.strength }.coerceIn(0.1f, 1f)
            val radius = (maxStr * max(w, h) * 0.022f).roundToInt().coerceIn(3, 28)
            val blurred = stackBlurCopy(bmp, radius)
            val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val maskCanvas = Canvas(mask)
            val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            for (stroke in blur.strokes) {
                val rPx = (stroke.radiusNorm * minDim).coerceAtLeast(8f)
                val strokeAlpha = (stroke.strength.coerceIn(0.1f, 1f) * 255f).roundToInt()
                for (pt in stroke.points) {
                    val cx = pt.x * w
                    val cy = pt.y * h
                    blurPaint.shader = RadialGradient(
                        cx,
                        cy,
                        rPx,
                        intArrayOf(
                            Color.argb(strokeAlpha, 255, 255, 255),
                            Color.argb(0, 255, 255, 255),
                        ),
                        floatArrayOf(0.35f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                    maskCanvas.drawCircle(cx, cy, rPx, blurPaint)
                }
            }
            val maskedBlur = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val mCanvas = Canvas(maskedBlur)
            mCanvas.drawBitmap(blurred, 0f, 0f, null)
            val xfer = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
            mCanvas.drawBitmap(mask, 0f, 0f, xfer)
            Canvas(bmp).drawBitmap(maskedBlur, 0f, 0f, null)
            blurred.recycle()
            mask.recycle()
            maskedBlur.recycle()
        }
    }

    private fun stackBlurCopy(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 36)
        // Downscale -> 2-pass box blur -> smooth upscale for fast artifact-free Gaussian look
        val scaleDown = (r / 4f).coerceIn(1.5f, 6f)
        val sw = max(8, (src.width / scaleDown).roundToInt())
        val sh = max(8, (src.height / scaleDown).roundToInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val pixels = IntArray(sw * sh)
        val temp = IntArray(sw * sh)
        small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        val boxR = max(1, (r / scaleDown).roundToInt().coerceAtMost(8))

        // Horizontal + Vertical box blur twice approximates Gaussian
        repeat(2) {
            boxBlurHorizontal(pixels, temp, sw, sh, boxR)
            boxBlurVertical(temp, pixels, sw, sh, boxR)
        }
        small.setPixels(pixels, 0, sw, 0, 0, sw, sh)
        val out = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (out !== small) small.recycle()
        return out
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var sr = 0
                var sg = 0
                var sb = 0
                for (dx in -r..r) {
                    val sx = (x + dx).coerceIn(0, w - 1)
                    val c = src[row + sx]
                    sr += (c ushr 16) and 0xFF
                    sg += (c ushr 8) and 0xFF
                    sb += c and 0xFF
                }
                dst[row + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (x in 0 until w) {
            for (y in 0 until h) {
                var sr = 0
                var sg = 0
                var sb = 0
                for (dy in -r..r) {
                    val sy = (y + dy).coerceIn(0, h - 1)
                    val c = src[sy * w + x]
                    sr += (c ushr 16) and 0xFF
                    sg += (c ushr 8) and 0xFF
                    sb += c and 0xFF
                }
                dst[y * w + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
        }
    }

    private fun applyDrawStrokes(bmp: Bitmap, strokes: List<DrawStroke>) {
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val minDim = min(w, h)
        val layer = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(layer)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            paint.strokeWidth = (stroke.sizeNorm * minDim).coerceAtLeast(2f)
            if (stroke.isEraser) {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                paint.color = Color.TRANSPARENT
                paint.alpha = 255
            } else {
                paint.xfermode = null
                paint.color = stroke.colorArgb
                paint.alpha = (stroke.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt()
            }

            if (stroke.points.size == 1) {
                val p = stroke.points[0]
                layerCanvas.drawPoint(p.x * w, p.y * h, paint)
            } else {
                val path = Path()
                path.moveTo(stroke.points[0].x * w, stroke.points[0].y * h)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    val midX = (prev.x + curr.x) * 0.5f * w
                    val midY = (prev.y + curr.y) * 0.5f * h
                    path.quadTo(prev.x * w, prev.y * h, midX, midY)
                }
                val last = stroke.points.last()
                path.lineTo(last.x * w, last.y * h)
                layerCanvas.drawPath(path, paint)
            }
        }

        Canvas(bmp).drawBitmap(layer, 0f, 0f, null)
        layer.recycle()
    }

    private fun applyVignette(bmp: Bitmap, strength: Float) {
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val radius = max(w, h) * 0.72f
        val alpha = (strength.coerceIn(0f, 1f) * 190f).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f,
                h / 2f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb((alpha * 0.35f).roundToInt(), 0, 0, 0), Color.argb(alpha, 0, 0, 0)),
                floatArrayOf(0.42f, 0.78f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        Canvas(bmp).drawRect(0f, 0f, w, h, paint)
    }

    private fun applyGrain(bmp: Bitmap, amount: Float) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val rng = Random(42_019)
        val amp = (amount.coerceIn(0f, 1f) * 44f).roundToInt().coerceAtLeast(1)
        for (i in pixels.indices) {
            val noise = rng.nextInt(-amp, amp + 1)
            val c = pixels[i]
            val r = (((c ushr 16) and 0xFF) + noise).coerceIn(0, 255)
            val g = (((c ushr 8) and 0xFF) + noise).coerceIn(0, 255)
            val b = ((c and 0xFF) + noise).coerceIn(0, 255)
            pixels[i] = (c and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawStickerOnCanvas(canvas: Canvas, w: Float, h: Float, layer: StickerLayer) {
        val cx = layer.normX * w
        val cy = layer.normY * h
        val baseSize = min(w, h) * 0.19f * layer.scale
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)
        if (layer.kind == StickerKind.Emoji) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = baseSize
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            val yOffset = -(fm.ascent + fm.descent) / 2f
            canvas.drawText(layer.content, 0f, yOffset, paint)
        } else {
            val half = baseSize * 0.45f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.tintArgb
                style = Paint.Style.FILL
            }
            when (layer.content) {
                "circle" -> canvas.drawCircle(0f, 0f, half, paint)
                "ring" -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = baseSize * 0.10f
                    canvas.drawCircle(0f, 0f, half, paint)
                }
                "star" -> canvas.drawPath(buildStarPath(half, half * 0.44f, 5), paint)
                "spark" -> canvas.drawPath(buildStarPath(half, half * 0.25f, 4), paint)
                "heart" -> canvas.drawPath(buildHeartPath(half), paint)
                "badge" -> {
                    canvas.drawRoundRect(
                        RectF(-half, -half * 0.58f, half, half * 0.58f),
                        half * 0.35f,
                        half * 0.35f,
                        paint,
                    )
                }
            }
        }
        canvas.restore()
    }

    private fun buildStarPath(outerR: Float, innerR: Float, points: Int): Path {
        val path = Path()
        val step = Math.PI / points
        var angle = -Math.PI / 2.0
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val x = (cos(angle) * r).toFloat()
            val y = (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            angle += step
        }
        path.close()
        return path
    }

    private fun buildHeartPath(size: Float): Path {
        return Path().apply {
            moveTo(0f, size * 0.78f)
            cubicTo(-size * 1.1f, size * 0.12f, -size * 0.9f, -size * 0.85f, 0f, -size * 0.28f)
            cubicTo(size * 0.9f, -size * 0.85f, size * 1.1f, size * 0.12f, 0f, size * 0.78f)
            close()
        }
    }

    private fun drawTextOnCanvas(
        context: Context?,
        canvas: Canvas,
        w: Float,
        h: Float,
        layer: TextLayer,
    ) {
        val displayText = EditorFonts.applyTransform(layer.text, layer.textTransform)
        if (displayText.isBlank()) return
        val cx = layer.normX * w
        val cy = layer.normY * h
        val textSizePx = w * (layer.fontSizeSp / 360f) * layer.scale
        val typeface = resolveTypeface(context, layer.font)
        val mainColor = EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity)
        val effectColor = EditorFonts.argbWithAlpha(layer.effectColorArgb, (layer.effectIntensity * layer.opacity).coerceIn(0f, 1f))
        val isBoldish = layer.weight == TextWeightOption.Bold || layer.weight == TextWeightOption.SemiBold

        fun makeTextPaint(fillColor: Int = mainColor, strokeMode: Boolean = false, strokeW: Float = 0f): TextPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = textSizePx
                color = fillColor
                this.typeface = typeface
                isFakeBoldText = isBoldish
                textSkewX = if (layer.italic) -0.22f else 0f
                isUnderlineText = layer.underline
                letterSpacing = layer.letterSpacingEm
                if (strokeMode) {
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW.coerceAtLeast(1.5f)
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                }
            }

        val maxWidth = (w * 0.86f).roundToInt().coerceAtLeast(64)
        val alignment = when (layer.align) {
            TextAlignOption.Left -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.Center -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.Right -> Layout.Alignment.ALIGN_OPPOSITE
        }

        fun buildLayout(paint: TextPaint): StaticLayout =
            StaticLayout.Builder.obtain(displayText, 0, displayText.length, paint, maxWidth)
                .setAlignment(alignment)
                .setLineSpacing(0f, layer.lineHeightMultiplier.coerceIn(0.85f, 2.2f))
                .setIncludePad(false)
                .build()

        val basePaint = makeTextPaint()
        val measureLayout = buildLayout(basePaint)

        var contentW = 0f
        for (line in 0 until measureLayout.lineCount) {
            contentW = max(contentW, measureLayout.getLineWidth(line))
        }
        val contentH = measureLayout.height.toFloat()

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)

        // Background box/pill (from either explicit bgStyle or Background effect)
        val showBg = layer.bgStyle != TextBgStyle.None || layer.effect == TextEffectType.Background
        if (showBg) {
            val padScale = 0.24f + layer.bgPadding.coerceIn(0f, 1f) * 0.65f
            val padX = textSizePx * padScale
            val padY = textSizePx * padScale * 0.56f
            val bgRect = RectF(
                -contentW / 2f - padX,
                -contentH / 2f - padY,
                contentW / 2f + padX,
                contentH / 2f + padY,
            )
            val maxR = min(bgRect.width(), bgRect.height()) * 0.5f
            val radius = if (layer.bgStyle == TextBgStyle.Pill) {
                maxR
            } else {
                maxR * layer.bgCornerRadius.coerceIn(0f, 1f)
            }
            val bgAlpha = (layer.bgOpacity * layer.opacity).coerceIn(0f, 1f)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = EditorFonts.argbWithAlpha(layer.bgColorArgb, bgAlpha)
            }
            canvas.drawRoundRect(bgRect, radius, radius, bgPaint)
        }

        // Translate to layout top-left matching StaticLayout alignment box
        canvas.translate(-maxWidth / 2f, -contentH / 2f)

        val offMag = textSizePx * 0.14f * (0.25f + layer.effectIntensity * 0.9f)
        val ox = layer.shadowOffsetX * offMag
        val oy = layer.shadowOffsetY * offMag
        val blurPx = (textSizePx * (0.04f + layer.shadowBlur * 0.36f)).coerceAtLeast(1f)
        val strokeW = (textSizePx * (0.03f + layer.outlineThickness * 0.10f)).coerceAtLeast(1.8f)

        when (layer.effect) {
            TextEffectType.None, TextEffectType.Background -> {
                measureLayout.draw(canvas)
            }
            TextEffectType.Shadow -> {
                val p = makeTextPaint(fillColor = mainColor).apply {
                    setShadowLayer(
                        blurPx,
                        if (abs(ox) < 0.01f) textSizePx * 0.035f else ox,
                        if (abs(oy) < 0.01f) textSizePx * 0.06f else oy,
                        effectColor,
                    )
                }
                buildLayout(p).draw(canvas)
            }
            TextEffectType.Lift -> {
                val p = makeTextPaint(fillColor = mainColor).apply {
                    setShadowLayer(
                        blurPx * 1.45f,
                        0f,
                        textSizePx * 0.04f,
                        EditorFonts.argbWithAlpha(0xFF000000.toInt(), (0.45f + layer.effectIntensity * 0.45f) * layer.opacity),
                    )
                }
                buildLayout(p).draw(canvas)
            }
            TextEffectType.Hollow -> {
                val strokePaint = makeTextPaint(fillColor = mainColor, strokeMode = true, strokeW = strokeW)
                buildLayout(strokePaint).draw(canvas)
            }
            TextEffectType.Splice -> {
                val shadowPaint = makeTextPaint(fillColor = effectColor)
                canvas.save()
                canvas.translate(textSizePx * 0.06f + ox * 0.4f, textSizePx * 0.06f + oy * 0.4f)
                buildLayout(shadowPaint).draw(canvas)
                canvas.restore()
                val strokePaint = makeTextPaint(fillColor = mainColor, strokeMode = true, strokeW = strokeW)
                buildLayout(strokePaint).draw(canvas)
            }
            TextEffectType.Echo -> {
                val stepX = (if (abs(ox) < 0.01f) textSizePx * 0.065f else ox * 0.65f)
                val stepY = (if (abs(oy) < 0.01f) textSizePx * 0.055f else oy * 0.65f)
                val echo2 = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity * 0.28f * layer.effectIntensity))
                canvas.save(); canvas.translate(stepX * 2f, stepY * 2f); buildLayout(echo2).draw(canvas); canvas.restore()
                val echo1 = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity * 0.52f * layer.effectIntensity))
                canvas.save(); canvas.translate(stepX, stepY); buildLayout(echo1).draw(canvas); canvas.restore()
                measureLayout.draw(canvas)
            }
            TextEffectType.Glitch -> {
                val shift = textSizePx * (0.03f + layer.effectIntensity * 0.06f)
                val cyanPaint = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(0xFF00F0FF.toInt(), layer.opacity * 0.88f))
                val magentaPaint = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(0xFFFF00A8.toInt(), layer.opacity * 0.88f))
                canvas.save(); canvas.translate(-shift, 0f); buildLayout(cyanPaint).draw(canvas); canvas.restore()
                canvas.save(); canvas.translate(shift, 0f); buildLayout(magentaPaint).draw(canvas); canvas.restore()
                measureLayout.draw(canvas)
            }
            TextEffectType.Neon -> {
                val glowColor = if (layer.effectColorArgb == 0xFF000000.toInt()) layer.colorArgb else layer.effectColorArgb
                val outerGlow = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(glowColor, layer.opacity * 0.85f)).apply {
                    setShadowLayer(blurPx * 2.1f, 0f, 0f, EditorFonts.argbWithAlpha(glowColor, layer.opacity * 0.95f))
                }
                buildLayout(outerGlow).draw(canvas)
                val corePaint = makeTextPaint(fillColor = EditorFonts.argbWithAlpha(0xFFFFFFFF.toInt(), layer.opacity)).apply {
                    setShadowLayer(blurPx * 0.9f, 0f, 0f, EditorFonts.argbWithAlpha(glowColor, layer.opacity))
                }
                buildLayout(corePaint).draw(canvas)
            }
        }
        canvas.restore()
    }

    private fun resolveTypeface(context: Context?, font: TextFontOption): Typeface {
        if (context != null) return EditorFonts.androidTypeface(context, font)
        return when (font) {
            TextFontOption.PlayfairDisplay,
            TextFontOption.Lora,
            TextFontOption.DMSerifDisplay,
            -> Typeface.SERIF
            TextFontOption.JetBrainsMono -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
    }

    private fun applyFrame(src: Bitmap, frame: FrameEdit): Bitmap {
        val minDim = min(src.width, src.height).toFloat()
        val borderPx = (minDim * (0.02f + frame.thickness * 0.10f)).roundToInt()
        val innerPadPx = (minDim * frame.innerPadding * 0.06f).roundToInt()
        val topPx = borderPx + innerPadPx
        val sidePx = borderPx + innerPadPx
        val bottomPx = when (frame.preset) {
            FramePreset.Polaroid -> (borderPx * 2.8f + innerPadPx).roundToInt()
            else -> borderPx + innerPadPx
        }
        val outW = src.width + sidePx * 2
        val outH = src.height + topPx + bottomPx
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val bgColor = when (frame.preset) {
            FramePreset.FilmBorder -> Color.BLACK
            else -> frame.colorArgb
        }
        canvas.drawColor(bgColor)

        val imgRect = RectF(
            sidePx.toFloat(),
            topPx.toFloat(),
            (sidePx + src.width).toFloat(),
            (topPx + src.height).toFloat(),
        )
        val cornerPx = when (frame.preset) {
            FramePreset.RoundedFrame -> minDim * (0.04f + frame.cornerRadius * 0.12f)
            else -> minDim * frame.cornerRadius * 0.05f
        }
        if (cornerPx > 1f) {
            val clipPath = Path().apply {
                addRoundRect(imgRect, cornerPx, cornerPx, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(src, imgRect.left, imgRect.top, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            canvas.drawBitmap(src, imgRect.left, imgRect.top, null)
        }

        if (frame.preset == FramePreset.GalleryMat && innerPadPx > 2) {
            val hairline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.5f, minDim * 0.002f)
                color = if (Color.luminance(bgColor) > 0.5f) Color.argb(60, 0, 0, 0) else Color.argb(70, 255, 255, 255)
            }
            canvas.drawRect(imgRect, hairline)
        }

        if (frame.preset == FramePreset.FilmBorder) {
            val sprocketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 235, 235, 235)
            }
            val holeW = max(4f, borderPx * 0.28f)
            val holeH = max(4f, borderPx * 0.36f)
            val step = holeW * 2.2f
            var hx = sidePx.toFloat()
            while (hx < outW - sidePx - holeW) {
                canvas.drawRoundRect(
                    RectF(hx, topPx * 0.32f, hx + holeW, topPx * 0.32f + holeH),
                    holeW * 0.2f,
                    holeW * 0.2f,
                    sprocketPaint,
                )
                canvas.drawRoundRect(
                    RectF(hx, outH - bottomPx * 0.68f, hx + holeW, outH - bottomPx * 0.68f + holeH),
                    holeW * 0.2f,
                    holeW * 0.2f,
                    sprocketPaint,
                )
                hx += step
            }
        }
        return out
    }

    suspend fun exportToMediaStore(
        context: Context,
        sourceUri: Uri,
        recipe: EditRecipe,
        config: ExportConfig,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        var insertedUri: Uri? = null
        val resolver = context.contentResolver
        try {
            val maxSide = config.maxDimensionPx ?: 4096
            val source = decodeOrientedBitmap(context, sourceUri, maxSidePx = maxSide)
                ?: return@withContext Result.failure(IOException("Unable to decode source image"))

            val rendered = try {
                renderRecipe(
                    source = source,
                    recipe = recipe,
                    applyCrop = true,
                    includeOverlays = true,
                    context = context,
                )
            } finally {
                source.recycle()
            }

            val timestamp = System.currentTimeMillis()
            val fileName = "Luma_${timestamp}.${config.format.extension}"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, config.format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Luma")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: run {
                    rendered.recycle()
                    return@withContext Result.failure(IOException("Failed to create MediaStore output"))
                }
            insertedUri = uri

            val compressFormat = when (config.format) {
                ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }

            val compressed = resolver.openOutputStream(uri)?.use { stream ->
                rendered.compress(compressFormat, config.quality.coerceIn(50, 100), stream)
            } ?: false
            rendered.recycle()

            if (!compressed) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext Result.failure(IOException("Compression failed"))
            }

            if (config.format == ExportFormat.JPEG) {
                copySafeExifTags(context, sourceUri, uri, preserveLocation = config.preserveLocationExif)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (t: Throwable) {
            insertedUri?.let { uri ->
                runCatching { resolver.delete(uri, null, null) }
            }
            Result.failure(t)
        }
    }

    private fun copySafeExifTags(
        context: Context,
        sourceUri: Uri,
        destUri: Uri,
        preserveLocation: Boolean,
    ) {
        runCatching {
            val srcExif = context.contentResolver.openInputStream(sourceUri)?.use { ExifInterface(it) } ?: return
            val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(destUri, "rw") ?: return
            pfd.use {
                val dstExif = ExifInterface(it.fileDescriptor)
                val safeTags = buildList {
                    add(ExifInterface.TAG_MAKE)
                    add(ExifInterface.TAG_MODEL)
                    add(ExifInterface.TAG_DATETIME)
                    add(ExifInterface.TAG_DATETIME_ORIGINAL)
                    add(ExifInterface.TAG_F_NUMBER)
                    add(ExifInterface.TAG_EXPOSURE_TIME)
                    add(ExifInterface.TAG_ISO_SPEED_RATINGS)
                    add(ExifInterface.TAG_FOCAL_LENGTH)
                    add(ExifInterface.TAG_WHITE_BALANCE)
                    add(ExifInterface.TAG_FLASH)
                    if (preserveLocation) {
                        add(ExifInterface.TAG_GPS_LATITUDE)
                        add(ExifInterface.TAG_GPS_LATITUDE_REF)
                        add(ExifInterface.TAG_GPS_LONGITUDE)
                        add(ExifInterface.TAG_GPS_LONGITUDE_REF)
                        add(ExifInterface.TAG_GPS_ALTITUDE)
                    }
                }
                for (tag in safeTags) {
                    srcExif.getAttribute(tag)?.let { value ->
                        dstExif.setAttribute(tag, value)
                    }
                }
                dstExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                dstExif.setAttribute(ExifInterface.TAG_SOFTWARE, "LUMA Studio")
                dstExif.saveAttributes()
            }
        }
    }
}
