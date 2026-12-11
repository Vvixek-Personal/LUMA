package com.agon.app.ui.editor

import java.util.UUID

enum class EditorTool(val label: String) {
    Filters("Filters"),
    Retouch("Retouch"),
    Adjust("Adjust"),
    LumiAI("LumiAI"),
    Stickers("Stickers"),
    Text("Text"),
    Crop("Crop"),
    Draw("Draw"),
    Frames("Frames"),
    Blur("Blur"),
}

enum class FilterCategory(val label: String) {
    Trends("Trends"),
    Mood("Mood"),
    Cities("Cities"),
    Movies("Movies"),
    Retro("Retro"),
}

data class ColorAdjustments(
    val exposure: Float = 0f,     // -1f..1f
    val brightness: Float = 0f,   // -1f..1f
    val contrast: Float = 0f,     // -1f..1f
    val saturation: Float = 0f,   // -1f..1f
    val temperature: Float = 0f,  // -1f..1f
    val tint: Float = 0f,         // -1f..1f
    val highlights: Float = 0f,   // -1f..1f
    val shadows: Float = 0f,      // -1f..1f
    val whites: Float = 0f,       // -1f..1f
    val blacks: Float = 0f,       // -1f..1f
    val fade: Float = 0f,         // 0f..1f
    val sharpness: Float = 0f,    // 0f..1f
    val clarity: Float = 0f,      // 0f..1f
    val vignette: Float = 0f,     // 0f..1f
    val grain: Float = 0f,        // 0f..1f
) {
    fun isDefault(): Boolean = this == DEFAULT

    companion object {
        val DEFAULT = ColorAdjustments()
    }
}

data class FilterPreset(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val adjustments: ColorAdjustments,
    val redScale: Float = 1f,
    val greenScale: Float = 1f,
    val blueScale: Float = 1f,
    val redOffset: Float = 0f,
    val greenOffset: Float = 0f,
    val blueOffset: Float = 0f,
)

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    Free("Free", null),
    Original("Original", null),
    Square1x1("1:1", 1f),
    Ratio4x3("4:3", 4f / 3f),
    Ratio3x2("3:2", 3f / 2f),
    Ratio16x9("16:9", 16f / 9f),
    Ratio9x16("9:16", 9f / 16f),
}

data class CropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    val isFull: Boolean get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f
}

data class GeometryEdit(
    val cropRect: CropRect = CropRect(),
    val aspectRatio: CropAspectRatio = CropAspectRatio.Original,
    val rotationDegrees: Int = 0,
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
) {
    fun isDefault(): Boolean =
        cropRect.isFull &&
            rotationDegrees % 360 == 0 &&
            kotlin.math.abs(straightenDegrees) < 0.05f &&
            !flipHorizontal &&
            !flipVertical
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
)

enum class RetouchToolType(val label: String) {
    Blemish("Blemish"),
    SpotHeal("Spot Heal"),
    ObjectErase("Object"),
    RedEye("Red Eye"),
    SkinSmooth("Smooth"),
    DetailBoost("Detail"),
}

data class RetouchStroke(
    val id: String = UUID.randomUUID().toString(),
    val type: RetouchToolType,
    val points: List<NormalizedPoint>,
    val radiusNorm: Float,
    val strength: Float,
    val feather: Float,
)

data class DrawStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<NormalizedPoint>,
    val colorArgb: Int,
    val sizeNorm: Float,
    val opacity: Float,
    val isEraser: Boolean = false,
)

enum class BlurMode(val label: String) {
    FullGaussian("Gaussian"),
    BrushBlur("Selective"),
}

data class BlurBrushStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<NormalizedPoint>,
    val radiusNorm: Float,
    val strength: Float,
)

data class BlurEdit(
    val globalStrength: Float = 0f,
    val brushStrength: Float = 0.65f,
    val brushRadiusNorm: Float = 0.06f,
    val strokes: List<BlurBrushStroke> = emptyList(),
) {
    fun isDefault(): Boolean = globalStrength <= 0.005f && strokes.isEmpty()
}

enum class StickerKind {
    Emoji,
    Shape,
}

data class StickerLayer(
    val id: String = UUID.randomUUID().toString(),
    val kind: StickerKind,
    val content: String,
    val tintArgb: Int = 0xFFFFFFFF.toInt(),
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
)

enum class TextFontOption(val label: String) {
    Sans("Sans"),
    Serif("Serif"),
    Mono("Mono"),
    Display("Display"),
}

enum class TextAlignOption(val label: String) {
    Left("Left"),
    Center("Center"),
    Right("Right"),
}

enum class TextBgStyle(val label: String) {
    None("None"),
    Pill("Pill"),
    TranslucentBox("Box"),
}

data class TextLayer(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val font: TextFontOption = TextFontOption.Sans,
    val fontSizeSp: Float = 26f,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val align: TextAlignOption = TextAlignOption.Center,
    val bold: Boolean = true,
    val italic: Boolean = false,
    val hasOutline: Boolean = false,
    val hasShadow: Boolean = true,
    val bgStyle: TextBgStyle = TextBgStyle.None,
    val bgColorArgb: Int = 0xCC101216.toInt(),
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
)

enum class FramePreset(val label: String) {
    None("None"),
    Classic("Classic"),
    GalleryMat("Gallery"),
    FilmBorder("Cinema"),
    Polaroid("Instant"),
    RoundedFrame("Soft"),
}

data class FrameEdit(
    val preset: FramePreset = FramePreset.None,
    val thickness: Float = 0.35f,
    val innerPadding: Float = 0f,
    val cornerRadius: Float = 0.15f,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
) {
    fun isDefault(): Boolean = preset == FramePreset.None
}

data class EditRecipe(
    val filterId: String = "none",
    val filterIntensity: Float = 1f,
    val adjustments: ColorAdjustments = ColorAdjustments.DEFAULT,
    val geometry: GeometryEdit = GeometryEdit(),
    val retouchStrokes: List<RetouchStroke> = emptyList(),
    val skinSmoothIntensity: Float = 0f,
    val retouchSharpenIntensity: Float = 0f,
    val drawStrokes: List<DrawStroke> = emptyList(),
    val stickerLayers: List<StickerLayer> = emptyList(),
    val textLayers: List<TextLayer> = emptyList(),
    val frame: FrameEdit = FrameEdit(),
    val blur: BlurEdit = BlurEdit(),
) {
    val hasEdits: Boolean
        get() = filterId != "none" ||
            !adjustments.isDefault() ||
            !geometry.isDefault() ||
            retouchStrokes.isNotEmpty() ||
            skinSmoothIntensity > 0.005f ||
            retouchSharpenIntensity > 0.005f ||
            drawStrokes.isNotEmpty() ||
            stickerLayers.isNotEmpty() ||
            textLayers.isNotEmpty() ||
            !frame.isDefault() ||
            !blur.isDefault()
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp"),
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.JPEG,
    val quality: Int = 95,
    val maxDimensionPx: Int? = null,
    val preserveLocationExif: Boolean = false,
)

data class SourceImageMeta(
    val width: Int,
    val height: Int,
    val exifOrientation: Int,
) {
    val orientedWidth: Int
        get() = if (isRotated90Or270) height else width
    val orientedHeight: Int
        get() = if (isRotated90Or270) width else height
    val isRotated90Or270: Boolean
        get() = exifOrientation == android.media.ExifInterface.ORIENTATION_ROTATE_90 ||
            exifOrientation == android.media.ExifInterface.ORIENTATION_ROTATE_270 ||
            exifOrientation == android.media.ExifInterface.ORIENTATION_TRANSPOSE ||
            exifOrientation == android.media.ExifInterface.ORIENTATION_TRANSVERSE
}
