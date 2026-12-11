package com.agon.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt

private val StudioMuted = Color(0xFF7D818B)
private val StudioTile = Color(0xFF1A1C21)

private val PaletteColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFF101114.toInt(),
    0xFFFF5A5F.toInt(),
    0xFFFFB400.toInt(),
    0xFF00C48C.toInt(),
    0xFF3897F0.toInt(),
    0xFFA77BFF.toInt(),
    0xFFFF85C0.toInt(),
)

private val BuiltinEmojis = listOf(
    "✨", "☀️", "🌿", "🌊", "📸", "🎞️", "🖤", "🤍", "🔥", "💫", "🌸", "🦋", "🏔️", "🌙",
)

private val BuiltinShapes = listOf(
    "circle" to "Circle",
    "ring" to "Ring",
    "star" to "Star",
    "spark" to "Spark",
    "heart" to "Heart",
    "badge" to "Pill",
)

@Composable
fun CropToolPanel(
    geometry: GeometryEdit,
    sourceAspect: Float,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onSelectAspect: (CropAspectRatio) -> Unit,
    onStraightenLive: (Float) -> Unit,
    onStraightenCommit: () -> Unit,
    onResetGeometry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        // Straighten slider + Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Straighten ${geometry.straightenDegrees.roundToInt()}°",
                color = Color.White,
                fontSize = 11.5.sp,
                modifier = Modifier.width(96.dp),
            )
            StudioSlider(
                value = geometry.straightenDegrees,
                valueRange = -45f..45f,
                onValueChange = onStraightenLive,
                onValueChangeFinished = onStraightenCommit,
                modifier = Modifier.weight(1f),
            )
            if (!geometry.isDefault()) {
                Text(
                    text = "Reset",
                    color = Color(0xFFA8C7FA),
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .clickable(onClick = onResetGeometry)
                        .padding(4.dp),
                )
            }
        }

        // Transform buttons (Rotate L/R, Flip H/V)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioActionPill(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "Rotate L",
                onClick = onRotateLeft,
            )
            StudioActionPill(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "Rotate R",
                onClick = onRotateRight,
            )
            StudioActionPill(
                icon = Icons.Outlined.Flip,
                label = "Flip H",
                active = geometry.flipHorizontal,
                onClick = onFlipH,
            )
            StudioActionPill(
                icon = Icons.Outlined.Flip,
                label = "Flip V",
                active = geometry.flipVertical,
                onClick = onFlipV,
            )
        }

        // Aspect ratios
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CropAspectRatio.entries) { ratio ->
                StudioChip(
                    label = ratio.label,
                    selected = geometry.aspectRatio == ratio,
                    onClick = { onSelectAspect(ratio) },
                )
            }
        }
    }
}

fun fitCropRectToAspect(targetAspect: Float?, imageAspect: Float): CropRect {
    if (targetAspect == null || targetAspect <= 0f) return CropRect()
    val normAspect = targetAspect / imageAspect.coerceAtLeast(0.1f)
    return if (normAspect >= 1f) {
        val h = (1f / normAspect).coerceIn(0.15f, 1f)
        val top = (1f - h) * 0.5f
        CropRect(0f, top, 1f, top + h)
    } else {
        val w = normAspect.coerceIn(0.15f, 1f)
        val left = (1f - w) * 0.5f
        CropRect(left, 0f, left + w, 1f)
    }
}

@Composable
fun StickersToolPanel(
    selectedSticker: StickerLayer?,
    onAddEmoji: (String) -> Unit,
    onAddShape: (String, Int) -> Unit,
    onUpdateSelectedLive: (StickerLayer) -> Unit,
    onUpdateSelectedCommit: (StickerLayer) -> Unit,
    onDeleteSelected: () -> Unit,
) {
    var shapeTint by remember { mutableStateOf(PaletteColors[0]) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        if (selectedSticker != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Size", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = selectedSticker.scale,
                    valueRange = 0.4f..2.8f,
                    onValueChange = { onUpdateSelectedLive(selectedSticker.copy(scale = it)) },
                    onValueChangeFinished = { onUpdateSelectedCommit(selectedSticker) },
                    modifier = Modifier.weight(1f),
                )
                Text("Angle", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = selectedSticker.rotationDeg,
                    valueRange = -180f..180f,
                    onValueChange = { onUpdateSelectedLive(selectedSticker.copy(rotationDeg = it)) },
                    onValueChangeFinished = { onUpdateSelectedCommit(selectedSticker) },
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete sticker",
                    tint = Color(0xFFFF7A7A),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDeleteSelected),
                )
            }
        }

        // Shapes + Color Dots
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(BuiltinShapes) { (id, label) ->
                StudioChip(
                    label = label,
                    selected = false,
                    onClick = { onAddShape(id, shapeTint) },
                )
            }
            items(PaletteColors) { argb ->
                val active = shapeTint == argb
                ColorDot(
                    color = Color(argb),
                    selected = active,
                    onClick = {
                        shapeTint = argb
                        if (selectedSticker != null && selectedSticker.kind == StickerKind.Shape) {
                            onUpdateSelectedCommit(selectedSticker.copy(tintArgb = argb))
                        }
                    },
                )
            }
        }

        // Emoji row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(BuiltinEmojis) { emoji ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioTile)
                        .clickable { onAddEmoji(emoji) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = 19.sp)
                }
            }
        }
    }
}

@Composable
fun TextToolPanel(
    selectedText: TextLayer?,
    onAddTextClick: () -> Unit,
    onEditTextClick: (TextLayer) -> Unit,
    onUpdateSelectedLive: (TextLayer) -> Unit,
    onUpdateSelectedCommit: (TextLayer) -> Unit,
    onDeleteSelected: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        if (selectedText == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Tap a text layer to style, drag, pinch or rotate",
                    color = StudioMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                StudioActionPill(
                    icon = Icons.Outlined.Add,
                    label = "Add text",
                    active = true,
                    onClick = onAddTextClick,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioActionPill(
                    icon = Icons.Outlined.Add,
                    label = "New",
                    onClick = onAddTextClick,
                )
                StudioActionPill(
                    icon = Icons.Outlined.Edit,
                    label = "Edit",
                    onClick = { onEditTextClick(selectedText) },
                )
                StudioSlider(
                    value = selectedText.fontSizeSp,
                    valueRange = 14f..56f,
                    onValueChange = { onUpdateSelectedLive(selectedText.copy(fontSizeSp = it)) },
                    onValueChangeFinished = { onUpdateSelectedCommit(selectedText) },
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete text",
                    tint = Color(0xFFFF7A7A),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDeleteSelected),
                )
            }

            // Font + Styles + Background + Align
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(TextFontOption.entries) { font ->
                    StudioChip(
                        label = font.label,
                        selected = selectedText.font == font,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(font = font)) },
                    )
                }
                item {
                    StudioChip(
                        label = "Bold",
                        selected = selectedText.bold,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(bold = !selectedText.bold)) },
                    )
                }
                item {
                    StudioChip(
                        label = "Italic",
                        selected = selectedText.italic,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(italic = !selectedText.italic)) },
                    )
                }
                item {
                    StudioChip(
                        label = "Outline",
                        selected = selectedText.hasOutline,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(hasOutline = !selectedText.hasOutline)) },
                    )
                }
                item {
                    StudioChip(
                        label = "Shadow",
                        selected = selectedText.hasShadow,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(hasShadow = !selectedText.hasShadow)) },
                    )
                }
                item {
                    val nextBg = when (selectedText.bgStyle) {
                        TextBgStyle.None -> TextBgStyle.Pill
                        TextBgStyle.Pill -> TextBgStyle.TranslucentBox
                        TextBgStyle.TranslucentBox -> TextBgStyle.None
                    }
                    StudioChip(
                        label = "Bg: ${selectedText.bgStyle.label}",
                        selected = selectedText.bgStyle != TextBgStyle.None,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(bgStyle = nextBg)) },
                    )
                }
                item {
                    val nextAlign = when (selectedText.align) {
                        TextAlignOption.Left -> TextAlignOption.Center
                        TextAlignOption.Center -> TextAlignOption.Right
                        TextAlignOption.Right -> TextAlignOption.Left
                    }
                    StudioChip(
                        label = selectedText.align.label,
                        selected = false,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(align = nextAlign)) },
                    )
                }
            }

            // Color dots
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PaletteColors) { argb ->
                    ColorDot(
                        color = Color(argb),
                        selected = selectedText.colorArgb == argb,
                        onClick = { onUpdateSelectedCommit(selectedText.copy(colorArgb = argb)) },
                    )
                }
            }
        }
    }
}

@Composable
fun DrawToolPanel(
    colorArgb: Int,
    sizeNorm: Float,
    opacity: Float,
    isEraser: Boolean,
    strokeCount: Int,
    onColorChange: (Int) -> Unit,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onEraserToggle: (Boolean) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioChip(
                label = "Brush",
                selected = !isEraser,
                onClick = { onEraserToggle(false) },
            )
            StudioChip(
                label = "Eraser",
                selected = isEraser,
                onClick = { onEraserToggle(true) },
            )
            if (strokeCount > 0) {
                Text(
                    text = "Undo stroke",
                    color = Color(0xFFA8C7FA),
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .clickable(onClick = onUndoStroke)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
                Text(
                    text = "Clear",
                    color = StudioMuted,
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .clickable(onClick = onClearStrokes)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Size", color = StudioMuted, fontSize = 11.sp)
            StudioSlider(
                value = sizeNorm,
                valueRange = 0.006f..0.055f,
                onValueChange = onSizeChange,
                modifier = Modifier.weight(1f),
            )
            Text("Opacity", color = StudioMuted, fontSize = 11.sp)
            StudioSlider(
                value = opacity,
                valueRange = 0.15f..1f,
                onValueChange = onOpacityChange,
                modifier = Modifier.weight(1f),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(PaletteColors) { argb ->
                ColorDot(
                    color = Color(argb),
                    selected = !isEraser && colorArgb == argb,
                    onClick = {
                        onEraserToggle(false)
                        onColorChange(argb)
                    },
                )
            }
        }
    }
}

@Composable
fun FramesToolPanel(
    frame: FrameEdit,
    onSelectPreset: (FramePreset) -> Unit,
    onFrameLive: (FrameEdit) -> Unit,
    onFrameCommit: (FrameEdit) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        if (!frame.isDefault()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Width", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = frame.thickness,
                    valueRange = 0.05f..1f,
                    onValueChange = { onFrameLive(frame.copy(thickness = it)) },
                    onValueChangeFinished = { onFrameCommit(frame) },
                    modifier = Modifier.weight(1f),
                )
                Text("Space", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = frame.innerPadding,
                    valueRange = 0f..1f,
                    onValueChange = { onFrameLive(frame.copy(innerPadding = it)) },
                    onValueChangeFinished = { onFrameCommit(frame) },
                    modifier = Modifier.weight(1f),
                )
                Text("Round", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = frame.cornerRadius,
                    valueRange = 0f..1f,
                    onValueChange = { onFrameLive(frame.copy(cornerRadius = it)) },
                    onValueChangeFinished = { onFrameCommit(frame) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(FramePreset.entries) { preset ->
                StudioChip(
                    label = preset.label,
                    selected = frame.preset == preset,
                    onClick = { onSelectPreset(preset) },
                )
            }
            if (!frame.isDefault() && frame.preset != FramePreset.FilmBorder) {
                items(PaletteColors.take(6)) { argb ->
                    ColorDot(
                        color = Color(argb),
                        selected = frame.colorArgb == argb,
                        onClick = { onFrameCommit(frame.copy(colorArgb = argb)) },
                    )
                }
            }
        }
    }
}

@Composable
fun BlurToolPanel(
    mode: BlurMode,
    blur: BlurEdit,
    onModeChange: (BlurMode) -> Unit,
    onBlurLive: (BlurEdit) -> Unit,
    onBlurCommit: (BlurEdit) -> Unit,
    onClearBrush: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BlurMode.entries.forEach { option ->
                StudioChip(
                    label = option.label,
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                )
            }
            if (mode == BlurMode.BrushBlur && blur.strokes.isNotEmpty()) {
                Text(
                    text = "Clear brush",
                    color = Color(0xFFA8C7FA),
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .clickable(onClick = onClearBrush)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }

        if (mode == BlurMode.FullGaussian) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Gaussian", color = Color.White, fontSize = 11.5.sp)
                StudioSlider(
                    value = blur.globalStrength,
                    valueRange = 0f..1f,
                    onValueChange = { onBlurLive(blur.copy(globalStrength = it)) },
                    onValueChangeFinished = { onBlurCommit(blur) },
                    modifier = Modifier.weight(1f),
                )
                Text("${(blur.globalStrength * 100f).roundToInt()}%", color = StudioMuted, fontSize = 11.sp)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Strength", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = blur.brushStrength,
                    valueRange = 0.15f..1f,
                    onValueChange = { onBlurLive(blur.copy(brushStrength = it)) },
                    onValueChangeFinished = { onBlurCommit(blur) },
                    modifier = Modifier.weight(1f),
                )
                Text("Radius", color = StudioMuted, fontSize = 11.sp)
                StudioSlider(
                    value = blur.brushRadiusNorm,
                    valueRange = 0.02f..0.14f,
                    onValueChange = { onBlurLive(blur.copy(brushRadiusNorm = it)) },
                    onValueChangeFinished = { onBlurCommit(blur) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun TextInputDialog(
    initialText: String,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit text" else "Add text") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text("Type caption or quote") },
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = value.trim().isNotEmpty(),
            ) {
                Text(if (isEditing) "Update" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ExportOptionsDialog(
    sourceMeta: SourceImageMeta?,
    initialConfig: ExportConfig,
    onDismiss: () -> Unit,
    onExport: (ExportConfig) -> Unit,
) {
    var format by remember { mutableStateOf(initialConfig.format) }
    var quality by remember { mutableStateOf(initialConfig.quality) }
    var maxDim by remember { mutableStateOf(initialConfig.maxDimensionPx) }
    var keepLocation by remember { mutableStateOf(initialConfig.preserveLocationExif) }

    val resolutionChoices = listOf(
        null to "Full (${sourceMeta?.let { "${min(4096, max(it.orientedWidth, it.orientedHeight))}px" } ?: "Original"})",
        2048 to "High (2048px)",
        1080 to "Share (1080px)",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export photo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Format", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        StudioChip(
                            label = fmt.label,
                            selected = format == fmt,
                            onClick = { format = fmt },
                        )
                    }
                }
                if (format != ExportFormat.PNG) {
                    Text("Quality: $quality%", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    StudioSlider(
                        value = quality.toFloat(),
                        valueRange = 60f..100f,
                        onValueChange = { quality = it.roundToInt() },
                    )
                }
                Text("Resolution", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    resolutionChoices.forEach { (dim, label) ->
                        StudioChip(
                            label = label,
                            selected = maxDim == dim,
                            onClick = { maxDim = dim },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Keep location metadata", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = keepLocation, onCheckedChange = { keepLocation = it })
                }
                Text(
                    text = "Saves a new copy in Pictures/Luma without altering your original photo.",
                    color = StudioMuted,
                    fontSize = 11.5.sp,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onExport(
                        ExportConfig(
                            format = format,
                            quality = quality,
                            maxDimensionPx = maxDim,
                            preserveLocationExif = keepLocation,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF101114)),
                modifier = Modifier.testTag("confirm_export_button"),
            ) {
                Text("Export")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun UnsavedChangesDialog(
    onDiscard: () -> Unit,
    onContinue: () -> Unit,
    onSaveAndExit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onContinue,
        title = { Text("Unsaved edits") },
        text = { Text("You have changes in LUMA Studio. Discard them, keep editing, or export a new copy?") },
        confirmButton = {
            TextButton(onClick = onSaveAndExit) { Text("Save") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDiscard) {
                    Text("Discard", color = Color(0xFFFF7A7A))
                }
                TextButton(onClick = onContinue) { Text("Continue") }
            }
        },
    )
}

@Composable
private fun StudioActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color.White else StudioTile)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color(0xFF101114) else Color.White,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            color = if (active) Color(0xFF101114) else Color(0xFFE1E4EA),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ColorDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                shape = CircleShape,
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
    )
}

private fun max(a: Int, b: Int): Int = if (a > b) a else b
