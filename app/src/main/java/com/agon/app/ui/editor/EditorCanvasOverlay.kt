package com.agon.app.ui.editor

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CropHandle {
    TopLeft, TopRight, BottomLeft, BottomRight,
    Left, Top, Right, Bottom,
    Move, None,
}

@Composable
fun StudioPreviewCanvas(
    displayBitmap: Bitmap?,
    originalBitmap: Bitmap?,
    recipe: EditRecipe,
    activeTool: EditorTool,
    showingOriginal: Boolean,
    retouchTool: RetouchToolType,
    retouchRadiusNorm: Float,
    blurMode: BlurMode,
    drawColorArgb: Int,
    drawSizeNorm: Float,
    drawOpacity: Float,
    drawIsEraser: Boolean,
    selectedStickerId: String?,
    selectedTextId: String?,
    onSelectSticker: (String?) -> Unit,
    onSelectText: (String?) -> Unit,
    onEditTextRequest: (TextLayer) -> Unit,
    onToggleOriginal: () -> Unit,
    onHoldOriginalChanged: (Boolean) -> Unit,
    onLiveRecipeChange: (EditRecipe) -> Unit,
    onCommitRecipe: (EditRecipe) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBitmap = if (showingOriginal) originalBitmap else displayBitmap
    var zoomScale by remember(recipe.geometry.rotationDegrees, activeTool) { mutableFloatStateOf(1f) }
    var panOffset by remember(recipe.geometry.rotationDegrees, activeTool) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    // Live freehand stroke preview state
    val livePoints = remember { mutableStateListOf<NormalizedPoint>() }
    var brushCursorPos by remember { mutableStateOf<Offset?>(null) }

    val isBrushTool = !showingOriginal && (
        activeTool == EditorTool.Draw ||
            (activeTool == EditorTool.Retouch && retouchTool != RetouchToolType.SkinSmooth && retouchTool != RetouchToolType.DetailBoost) ||
            (activeTool == EditorTool.Blur && blurMode == BlurMode.BrushBlur)
        )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (activeBitmap == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF14161A)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Loading studio preview…", color = Color(0xFF9AA0AE), style = MaterialTheme.typography.bodyMedium)
            }
            return@Box
        }

        val imgRatio = (activeBitmap.width.toFloat() / activeBitmap.height.toFloat()).let {
            if (it.isFinite() && it > 0f) it else 1f
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val containerModifier = if (maxWidth / maxHeight > imgRatio) {
                Modifier.aspectRatio(imgRatio, matchHeightConstraintsFirst = true)
            } else {
                Modifier.aspectRatio(imgRatio, matchHeightConstraintsFirst = false)
            }

            Box(
                modifier = containerModifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0E0F12))
                    .onSizeChanged { boxSize = it }
                    .then(
                        if (!isBrushTool && activeTool != EditorTool.Crop) {
                            Modifier
                                .pointerInput(activeTool) {
                                    detectTapGestures(
                                        onTap = {
                                            onSelectSticker(null)
                                            onSelectText(null)
                                        },
                                        onDoubleTap = {
                                            if (zoomScale > 1.05f) {
                                                zoomScale = 1f
                                                panOffset = Offset.Zero
                                            } else {
                                                zoomScale = 2.2f
                                            }
                                        },
                                    )
                                }
                                .pointerInput(activeTool) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.count { it.pressed }
                                            if (pressed == 0) break
                                            if (pressed >= 2 || zoomScale > 1.01f) {
                                                val z = event.calculateZoom()
                                                val p = event.calculatePan()
                                                val newZoom = (zoomScale * z).coerceIn(1f, 4f)
                                                val maxX = ((newZoom - 1f) * size.width * 0.5f).coerceAtLeast(0f)
                                                val maxY = ((newZoom - 1f) * size.height * 0.5f).coerceAtLeast(0f)
                                                zoomScale = newZoom
                                                panOffset = if (newZoom <= 1.01f) {
                                                    Offset.Zero
                                                } else {
                                                    Offset(
                                                        (panOffset.x + p.x).coerceIn(-maxX, maxX),
                                                        (panOffset.y + p.y).coerceIn(-maxY, maxY),
                                                    )
                                                }
                                                if (pressed >= 2 || zoomScale > 1.01f) {
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }
                                    }
                                }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                ) {
                    Image(
                        bitmap = activeBitmap.asImageBitmap(),
                        contentDescription = "Edited photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Interactive Stickers & Text Overlays (exact parity with ImageProcessor export coordinates)
                    if (!showingOriginal && activeTool != EditorTool.Crop && boxSize.width > 0 && boxSize.height > 0) {
                        val density = LocalDensity.current
                        val wPx = boxSize.width.toFloat()
                        val hPx = boxSize.height.toFloat()

                        recipe.stickerLayers.forEach { layer ->
                            val isSelected = activeTool == EditorTool.Stickers && selectedStickerId == layer.id
                            InteractiveStickerOverlay(
                                layer = layer,
                                canvasW = wPx,
                                canvasH = hPx,
                                editable = activeTool == EditorTool.Stickers,
                                selected = isSelected,
                                onSelect = { onSelectSticker(layer.id) },
                                onDelete = {
                                    onCommitRecipe(
                                        recipe.copy(stickerLayers = recipe.stickerLayers.filterNot { it.id == layer.id }),
                                    )
                                    onSelectSticker(null)
                                },
                                onTransform = { nx, ny, sc, rot, commit ->
                                    val updated = recipe.copy(
                                        stickerLayers = recipe.stickerLayers.map {
                                            if (it.id == layer.id) {
                                                it.copy(normX = nx, normY = ny, scale = sc, rotationDeg = rot)
                                            } else {
                                                it
                                            }
                                        },
                                    )
                                    if (commit) onCommitRecipe(updated) else onLiveRecipeChange(updated)
                                },
                            )
                        }

                        recipe.textLayers.forEach { layer ->
                            val isSelected = activeTool == EditorTool.Text && selectedTextId == layer.id
                            InteractiveTextOverlay(
                                layer = layer,
                                canvasW = wPx,
                                canvasH = hPx,
                                editable = activeTool == EditorTool.Text,
                                selected = isSelected,
                                density = density,
                                onSelect = {
                                    if (isSelected) onEditTextRequest(layer) else onSelectText(layer.id)
                                },
                                onDelete = {
                                    onCommitRecipe(
                                        recipe.copy(textLayers = recipe.textLayers.filterNot { it.id == layer.id }),
                                    )
                                    onSelectText(null)
                                },
                                onTransform = { nx, ny, sc, rot, commit ->
                                    val updated = recipe.copy(
                                        textLayers = recipe.textLayers.map {
                                            if (it.id == layer.id) {
                                                it.copy(normX = nx, normY = ny, scale = sc, rotationDeg = rot)
                                            } else {
                                                it
                                            }
                                        },
                                    )
                                    if (commit) onCommitRecipe(updated) else onLiveRecipeChange(updated)
                                },
                            )
                        }
                    }

                    // Crop Interactive Overlay
                    if (!showingOriginal && activeTool == EditorTool.Crop) {
                        CropOverlayCanvas(
                            cropRect = recipe.geometry.cropRect,
                            aspectConstraint = when (recipe.geometry.aspectRatio) {
                                CropAspectRatio.Free -> null
                                CropAspectRatio.Original -> imgRatio
                                else -> recipe.geometry.aspectRatio.ratio
                            },
                            imageAspect = imgRatio,
                            onCropChange = { nextRect, commit ->
                                val next = recipe.copy(
                                    geometry = recipe.geometry.copy(cropRect = nextRect),
                                )
                                if (commit) onCommitRecipe(next) else onLiveRecipeChange(next)
                            },
                        )
                    }

                    // Brush Drawing / Retouch / Selective Blur Touch Layer
                    if (isBrushTool) {
                        val activeRadiusNorm = when (activeTool) {
                            EditorTool.Draw -> drawSizeNorm
                            EditorTool.Retouch -> retouchRadiusNorm
                            EditorTool.Blur -> recipe.blur.brushRadiusNorm
                            else -> 0.05f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(
                                    activeTool,
                                    retouchTool,
                                    retouchRadiusNorm,
                                    drawColorArgb,
                                    drawSizeNorm,
                                    drawOpacity,
                                    drawIsEraser,
                                    blurMode,
                                    recipe,
                                ) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            livePoints.clear()
                                            brushCursorPos = start
                                            livePoints.add(
                                                NormalizedPoint(
                                                    (start.x / size.width).coerceIn(0f, 1f),
                                                    (start.y / size.height).coerceIn(0f, 1f),
                                                ),
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pos = change.position
                                            brushCursorPos = pos
                                            val np = NormalizedPoint(
                                                (pos.x / size.width).coerceIn(0f, 1f),
                                                (pos.y / size.height).coerceIn(0f, 1f),
                                            )
                                            val last = livePoints.lastOrNull()
                                            if (last == null ||
                                                kotlin.math.hypot(
                                                    (np.x - last.x).toDouble(),
                                                    (np.y - last.y).toDouble(),
                                                ) > 0.006
                                            ) {
                                                livePoints.add(np)
                                            }
                                        },
                                        onDragEnd = {
                                            brushCursorPos = null
                                            val pts = livePoints.toList()
                                            livePoints.clear()
                                            if (pts.isNotEmpty()) {
                                                when (activeTool) {
                                                    EditorTool.Draw -> {
                                                        val stroke = DrawStroke(
                                                            points = pts,
                                                            colorArgb = drawColorArgb,
                                                            sizeNorm = drawSizeNorm,
                                                            opacity = drawOpacity,
                                                            isEraser = drawIsEraser,
                                                        )
                                                        onCommitRecipe(recipe.copy(drawStrokes = recipe.drawStrokes + stroke))
                                                    }
                                                    EditorTool.Retouch -> {
                                                        val stroke = RetouchStroke(
                                                            type = retouchTool,
                                                            points = pts,
                                                            radiusNorm = retouchRadiusNorm,
                                                            strength = 0.85f,
                                                            feather = 0.65f,
                                                        )
                                                        onCommitRecipe(recipe.copy(retouchStrokes = recipe.retouchStrokes + stroke))
                                                    }
                                                    EditorTool.Blur -> {
                                                        val stroke = BlurBrushStroke(
                                                            points = pts,
                                                            radiusNorm = recipe.blur.brushRadiusNorm,
                                                            strength = recipe.blur.brushStrength,
                                                        )
                                                        onCommitRecipe(
                                                            recipe.copy(
                                                                blur = recipe.blur.copy(strokes = recipe.blur.strokes + stroke),
                                                            ),
                                                        )
                                                    }
                                                    else -> Unit
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            brushCursorPos = null
                                            livePoints.clear()
                                        },
                                    )
                                },
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val minDim = min(size.width, size.height)
                                if (livePoints.isNotEmpty()) {
                                    val strokeWidthPx = (activeRadiusNorm * minDim).coerceAtLeast(3f)
                                    val previewColor = when (activeTool) {
                                        EditorTool.Draw -> if (drawIsEraser) {
                                            Color.White.copy(alpha = 0.55f)
                                        } else {
                                            Color(drawColorArgb).copy(alpha = drawOpacity)
                                        }
                                        EditorTool.Retouch -> Color.White.copy(alpha = 0.45f)
                                        EditorTool.Blur -> Color(0xFFA8C7FA).copy(alpha = 0.45f)
                                        else -> Color.White.copy(alpha = 0.4f)
                                    }
                                    val path = Path().apply {
                                        moveTo(livePoints[0].x * size.width, livePoints[0].y * size.height)
                                        for (i in 1 until livePoints.size) {
                                            lineTo(livePoints[i].x * size.width, livePoints[i].y * size.height)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = previewColor,
                                        style = Stroke(
                                            width = if (activeTool == EditorTool.Draw) strokeWidthPx else strokeWidthPx * 2f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                                brushCursorPos?.let { pos ->
                                    val r = (activeRadiusNorm * minDim).coerceAtLeast(10f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.85f),
                                        radius = r,
                                        center = pos,
                                        style = Stroke(width = 1.6.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                // "Original" badge while comparing
                AnimatedVisibility(
                    visible = showingOriginal,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Original",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                // Bottom-right Before/After Comparison control (matching reference screenshot)
                if (activeTool != EditorTool.Crop) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (showingOriginal) Color.White.copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.48f),
                            )
                            .border(
                                width = 0.65.dp,
                                color = Color.White.copy(alpha = if (showingOriginal) 0.9f else 0.22f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { onToggleOriginal() },
                                    onLongPress = { onHoldOriginalChanged(true) },
                                    onPress = {
                                        val released = tryAwaitRelease()
                                        if (released) {
                                            onHoldOriginalChanged(false)
                                        } else {
                                            onHoldOriginalChanged(false)
                                        }
                                    },
                                )
                            }
                            .testTag("before_after_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        BeforeAfterSplitIcon(
                            tint = if (showingOriginal) Color(0xFF111215) else Color.White,
                            size = 18.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CropOverlayCanvas(
    cropRect: CropRect,
    aspectConstraint: Float?,
    imageAspect: Float,
    onCropChange: (CropRect, Boolean) -> Unit,
) {
    var workingRect by remember(cropRect) { mutableStateOf(cropRect) }
    var activeHandle by remember { mutableStateOf(CropHandle.None) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(cropRect, aspectConstraint, imageAspect) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val nx = down.position.x / w
                    val ny = down.position.y / h
                    val r = workingRect
                    val hitTol = 0.08f
                    activeHandle = when {
                        abs(nx - r.left) < hitTol && abs(ny - r.top) < hitTol -> CropHandle.TopLeft
                        abs(nx - r.right) < hitTol && abs(ny - r.top) < hitTol -> CropHandle.TopRight
                        abs(nx - r.left) < hitTol && abs(ny - r.bottom) < hitTol -> CropHandle.BottomLeft
                        abs(nx - r.right) < hitTol && abs(ny - r.bottom) < hitTol -> CropHandle.BottomRight
                        abs(nx - r.left) < hitTol && ny in r.top..r.bottom -> CropHandle.Left
                        abs(nx - r.right) < hitTol && ny in r.top..r.bottom -> CropHandle.Right
                        abs(ny - r.top) < hitTol && nx in r.left..r.right -> CropHandle.Top
                        abs(ny - r.bottom) < hitTol && nx in r.left..r.right -> CropHandle.Bottom
                        nx in r.left..r.right && ny in r.top..r.bottom -> CropHandle.Move
                        else -> CropHandle.None
                    }
                    var prev = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            if (activeHandle != CropHandle.None) {
                                onCropChange(workingRect, true)
                            }
                            activeHandle = CropHandle.None
                            break
                        }
                        val dx = (change.position.x - prev.x) / w
                        val dy = (change.position.y - prev.y) / h
                        prev = change.position
                        if (activeHandle != CropHandle.None && (dx != 0f || dy != 0f)) {
                            change.consume()
                            workingRect = adjustCropRect(workingRect, activeHandle, dx, dy, aspectConstraint, imageAspect)
                            onCropChange(workingRect, false)
                        }
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val l = workingRect.left * size.width
            val t = workingRect.top * size.height
            val r = workingRect.right * size.width
            val b = workingRect.bottom * size.height
            val rw = r - l
            val rh = b - t

            // Dimmed outer areas
            val scrim = Color.Black.copy(alpha = 0.56f)
            drawRect(scrim, Offset.Zero, Size(size.width, t))
            drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
            drawRect(scrim, Offset(0f, t), Size(l, rh))
            drawRect(scrim, Offset(r, t), Size(size.width - r, rh))

            // Rule-of-thirds grid
            val gridColor = Color.White.copy(alpha = 0.35f)
            val gw = 0.8.dp.toPx()
            drawLine(gridColor, Offset(l + rw / 3f, t), Offset(l + rw / 3f, b), gw)
            drawLine(gridColor, Offset(l + rw * 2f / 3f, t), Offset(l + rw * 2f / 3f, b), gw)
            drawLine(gridColor, Offset(l, t + rh / 3f), Offset(r, t + rh / 3f), gw)
            drawLine(gridColor, Offset(l, t + rh * 2f / 3f), Offset(r, t + rh * 2f / 3f), gw)

            // Outer white border
            drawRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(l, t),
                size = Size(rw, rh),
                style = Stroke(width = 1.4.dp.toPx()),
            )

            // Corner L-brackets
            val cornerLen = min(20.dp.toPx(), min(rw, rh) * 0.25f)
            val cornerStroke = 3.dp.toPx()
            val brackets = Path().apply {
                moveTo(l, t + cornerLen); lineTo(l, t); lineTo(l + cornerLen, t)
                moveTo(r - cornerLen, t); lineTo(r, t); lineTo(r, t + cornerLen)
                moveTo(l, b - cornerLen); lineTo(l, b); lineTo(l + cornerLen, b)
                moveTo(r - cornerLen, b); lineTo(r, b); lineTo(r, b - cornerLen)
            }
            drawPath(brackets, Color.White, style = Stroke(width = cornerStroke, cap = StrokeCap.Round))
        }
    }
}

private fun adjustCropRect(
    current: CropRect,
    handle: CropHandle,
    dx: Float,
    dy: Float,
    aspectConstraint: Float?,
    imageAspect: Float,
): CropRect {
    val minSpan = 0.14f
    if (handle == CropHandle.Move) {
        val w = current.width
        val h = current.height
        val nl = (current.left + dx).coerceIn(0f, 1f - w)
        val nt = (current.top + dy).coerceIn(0f, 1f - h)
        return CropRect(nl, nt, nl + w, nt + h)
    }
    var l = current.left
    var t = current.top
    var r = current.right
    var b = current.bottom

    when (handle) {
        CropHandle.TopLeft -> {
            l = (l + dx).coerceIn(0f, r - minSpan)
            t = (t + dy).coerceIn(0f, b - minSpan)
        }
        CropHandle.TopRight -> {
            r = (r + dx).coerceIn(l + minSpan, 1f)
            t = (t + dy).coerceIn(0f, b - minSpan)
        }
        CropHandle.BottomLeft -> {
            l = (l + dx).coerceIn(0f, r - minSpan)
            b = (b + dy).coerceIn(t + minSpan, 1f)
        }
        CropHandle.BottomRight -> {
            r = (r + dx).coerceIn(l + minSpan, 1f)
            b = (b + dy).coerceIn(t + minSpan, 1f)
        }
        CropHandle.Left -> l = (l + dx).coerceIn(0f, r - minSpan)
        CropHandle.Right -> r = (r + dx).coerceIn(l + minSpan, 1f)
        CropHandle.Top -> t = (t + dy).coerceIn(0f, b - minSpan)
        CropHandle.Bottom -> b = (b + dy).coerceIn(t + minSpan, 1f)
        else -> Unit
    }

    if (aspectConstraint != null && aspectConstraint > 0f) {
        // normalized_width / normalized_height = aspectConstraint / imageAspect
        val normAspect = aspectConstraint / imageAspect.coerceAtLeast(0.1f)
        val curW = r - l
        val curH = b - t
        if (handle == CropHandle.Top || handle == CropHandle.Bottom) {
            val targetW = (curH * normAspect).coerceIn(minSpan, 1f)
            val cx = (l + r) * 0.5f
            l = (cx - targetW * 0.5f).coerceIn(0f, 1f - targetW)
            r = l + targetW
            val finalH = (r - l) / normAspect
            if (handle == CropHandle.Top) t = (b - finalH).coerceAtLeast(0f) else b = (t + finalH).coerceAtMost(1f)
        } else {
            val targetH = (curW / normAspect).coerceIn(minSpan, 1f)
            if (handle == CropHandle.TopLeft || handle == CropHandle.TopRight) {
                t = (b - targetH).coerceAtLeast(0f)
                val clampedW = ((b - t) * normAspect).coerceAtMost(1f - l)
                if (handle == CropHandle.TopLeft) l = r - clampedW else r = l + clampedW
            } else {
                b = (t + targetH).coerceAtMost(1f)
                val clampedW = ((b - t) * normAspect).coerceAtMost(1f - l)
                if (handle == CropHandle.BottomLeft) l = r - clampedW else r = l + clampedW
            }
        }
    }
    return CropRect(l.coerceIn(0f, 1f - minSpan), t.coerceIn(0f, 1f - minSpan), r.coerceIn(l + minSpan, 1f), b.coerceIn(t + minSpan, 1f))
}

@Composable
private fun InteractiveStickerOverlay(
    layer: StickerLayer,
    canvasW: Float,
    canvasH: Float,
    editable: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onTransform: (Float, Float, Float, Float, Boolean) -> Unit,
) {
    val minDim = min(canvasW, canvasH)
    val baseSizePx = minDim * 0.19f * layer.scale
    val baseSizeDp = with(LocalDensity.current) { baseSizePx.toDp() }
    val halfPx = baseSizePx * 0.5f

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (layer.normX * canvasW - halfPx).roundToInt(),
                    (layer.normY * canvasH - halfPx).roundToInt(),
                )
            }
            .size(baseSizeDp)
            .graphicsLayer { rotationZ = layer.rotationDeg }
            .then(
                if (selected) {
                    Modifier.border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                },
            )
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(layer.id) {
                            detectTapGestures(onTap = { onSelect() })
                        }
                        .pointerInput(layer.id, layer.normX, layer.normY, layer.scale, layer.rotationDeg, canvasW, canvasH) {
                            awaitEachGesture {
                                awaitFirstDown()
                                onSelect()
                                var nx = layer.normX
                                var ny = layer.normY
                                var sc = layer.scale
                                var rot = layer.rotationDeg
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) {
                                        onTransform(nx, ny, sc, rot, true)
                                        break
                                    }
                                    val pan = event.calculatePan()
                                    val z = event.calculateZoom()
                                    val r = event.calculateRotation()
                                    if (pan != Offset.Zero || z != 1f || r != 0f) {
                                        val cosR = cos(Math.toRadians(rot.toDouble())).toFloat()
                                        val sinR = sin(Math.toRadians(rot.toDouble())).toFloat()
                                        val worldDx = pan.x * cosR - pan.y * sinR
                                        val worldDy = pan.x * sinR + pan.y * cosR
                                        nx = (nx + worldDx / canvasW).coerceIn(0.05f, 0.95f)
                                        ny = (ny + worldDy / canvasH).coerceIn(0.05f, 0.95f)
                                        sc = (sc * z).coerceIn(0.4f, 3.2f)
                                        rot = (rot + r) % 360f
                                        event.changes.forEach { it.consume() }
                                        onTransform(nx, ny, sc, rot, false)
                                    }
                                }
                            }
                        }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (layer.kind == StickerKind.Emoji) {
            val spSize = with(LocalDensity.current) { (baseSizePx * 0.78f).toSp() }
            Text(text = layer.content, fontSize = spSize)
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val half = min(size.width, size.height) * 0.45f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val tint = Color(layer.tintArgb)
                when (layer.content) {
                    "circle" -> drawCircle(tint, radius = half, center = Offset(cx, cy))
                    "ring" -> drawCircle(tint, radius = half, center = Offset(cx, cy), style = Stroke(width = size.minDimension * 0.1f))
                    "star" -> drawPath(composeStarPath(cx, cy, half, half * 0.44f, 5), tint)
                    "spark" -> drawPath(composeStarPath(cx, cy, half, half * 0.25f, 4), tint)
                    "heart" -> drawPath(composeHeartPath(cx, cy, half), tint)
                    "badge" -> drawRoundRect(
                        color = tint,
                        topLeft = Offset(cx - half, cy - half * 0.58f),
                        size = Size(half * 2f, half * 1.16f),
                        cornerRadius = CornerRadius(half * 0.35f, half * 0.35f),
                    )
                }
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Remove sticker", tint = Color.Black, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun InteractiveTextOverlay(
    layer: TextLayer,
    canvasW: Float,
    canvasH: Float,
    editable: Boolean,
    selected: Boolean,
    density: androidx.compose.ui.unit.Density,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onTransform: (Float, Float, Float, Float, Boolean) -> Unit,
) {
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val fontSizeSp = with(density) { (canvasW * (layer.fontSizeSp / 360f) * layer.scale).toSp() }
    val fontFamily = when (layer.font) {
        TextFontOption.Sans -> FontFamily.SansSerif
        TextFontOption.Serif -> FontFamily.Serif
        TextFontOption.Mono -> FontFamily.Monospace
        TextFontOption.Display -> FontFamily.SansSerif
    }
    val textAlign = when (layer.align) {
        TextAlignOption.Left -> TextAlign.Start
        TextAlignOption.Center -> TextAlign.Center
        TextAlignOption.Right -> TextAlign.End
    }
    val bgModifier = when (layer.bgStyle) {
        TextBgStyle.None -> Modifier
        TextBgStyle.Pill -> Modifier
            .clip(CircleShape)
            .background(Color(layer.bgColorArgb))
            .padding(horizontal = 12.dp, vertical = 6.dp)
        TextBgStyle.TranslucentBox -> Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(layer.bgColorArgb))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    }

    Box(
        modifier = Modifier
            .onSizeChanged { measuredSize = it }
            .offset {
                IntOffset(
                    (layer.normX * canvasW - measuredSize.width / 2f).roundToInt(),
                    (layer.normY * canvasH - measuredSize.height / 2f).roundToInt(),
                )
            }
            .graphicsLayer { rotationZ = layer.rotationDeg }
            .then(
                if (selected) {
                    Modifier.border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                },
            )
            .padding(4.dp)
            .then(bgModifier)
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(layer.id, selected) {
                            detectTapGestures(onTap = { onSelect() })
                        }
                        .pointerInput(layer.id, layer.normX, layer.normY, layer.scale, layer.rotationDeg, canvasW, canvasH) {
                            awaitEachGesture {
                                awaitFirstDown()
                                var nx = layer.normX
                                var ny = layer.normY
                                var sc = layer.scale
                                var rot = layer.rotationDeg
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) {
                                        onTransform(nx, ny, sc, rot, true)
                                        break
                                    }
                                    val pan = event.calculatePan()
                                    val z = event.calculateZoom()
                                    val r = event.calculateRotation()
                                    if (pan != Offset.Zero || z != 1f || r != 0f) {
                                        val cosR = cos(Math.toRadians(rot.toDouble())).toFloat()
                                        val sinR = sin(Math.toRadians(rot.toDouble())).toFloat()
                                        val worldDx = pan.x * cosR - pan.y * sinR
                                        val worldDy = pan.x * sinR + pan.y * cosR
                                        nx = (nx + worldDx / canvasW).coerceIn(0.05f, 0.95f)
                                        ny = (ny + worldDy / canvasH).coerceIn(0.05f, 0.95f)
                                        sc = (sc * z).coerceIn(0.45f, 3.0f)
                                        rot = (rot + r) % 360f
                                        event.changes.forEach { it.consume() }
                                        onTransform(nx, ny, sc, rot, false)
                                    }
                                }
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Text(
            text = layer.text,
            color = Color(layer.colorArgb),
            textAlign = textAlign,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSizeSp,
                fontWeight = if (layer.bold || layer.font == TextFontOption.Display) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (layer.italic) FontStyle.Italic else FontStyle.Normal,
                shadow = if (layer.hasShadow) {
                    Shadow(color = Color.Black.copy(alpha = 0.72f), offset = Offset(0f, 3f), blurRadius = 8f)
                } else {
                    null
                },
            ),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Delete text", tint = Color.Black, modifier = Modifier.size(13.dp))
            }
        }
    }
}

private fun composeStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val step = Math.PI / points
    var angle = -Math.PI / 2.0
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        angle += step
    }
    path.close()
    return path
}

private fun composeHeartPath(cx: Float, cy: Float, size: Float): Path {
    return Path().apply {
        moveTo(cx, cy + size * 0.78f)
        cubicTo(cx - size * 1.1f, cy + size * 0.12f, cx - size * 0.9f, cy - size * 0.85f, cx, cy - size * 0.28f)
        cubicTo(cx + size * 0.9f, cy - size * 0.85f, cx + size * 1.1f, cy + size * 0.12f, cx, cy + size * 0.78f)
        close()
    }
}
