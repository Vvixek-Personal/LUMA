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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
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
    draftCropRect: CropRect,
    onDraftCropChange: (CropRect) -> Unit,
    onSelectSticker: (String?) -> Unit,
    onSelectText: (String?) -> Unit,
    onDuplicateText: (String) -> Unit,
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
    var isObjectGestureActive by remember { mutableStateOf(false) }

    // Brief "Now" indicator whenever leaving Original comparison mode
    var showNowBadge by remember { mutableStateOf(false) }
    var wasShowingOriginal by remember { mutableStateOf(false) }
    LaunchedEffect(showingOriginal) {
        if (wasShowingOriginal && !showingOriginal) {
            showNowBadge = true
            delay(850)
            showNowBadge = false
        }
        wasShowingOriginal = showingOriginal
    }

    val latestRecipe by rememberUpdatedState(recipe)
    val latestZoom by rememberUpdatedState(zoomScale)
    val latestPan by rememberUpdatedState(panOffset)
    val latestObjectActive by rememberUpdatedState(isObjectGestureActive)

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
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0E0F12))
                    .onSizeChanged { boxSize = it }
                    .then(
                        if (!isBrushTool && activeTool != EditorTool.Crop) {
                            Modifier
                                .pointerInput(activeTool) {
                                    detectTapGestures(
                                        onTap = {
                                            if (!latestObjectActive) {
                                                onSelectSticker(null)
                                                onSelectText(null)
                                            }
                                        },
                                        onDoubleTap = {
                                            if (!latestObjectActive && activeTool != EditorTool.Text) {
                                                if (latestZoom > 1.05f) {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                } else {
                                                    zoomScale = 2.2f
                                                }
                                            }
                                        },
                                    )
                                }
                                .pointerInput(activeTool) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = true)
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.count { it.pressed }
                                            if (pressed == 0) break
                                            if (latestObjectActive) continue
                                            if (event.changes.any { it.isConsumed }) continue
                                            if (pressed >= 2 || latestZoom > 1.01f) {
                                                val z = event.calculateZoom()
                                                val p = event.calculatePan()
                                                val newZoom = (latestZoom * z).coerceIn(1f, 4f)
                                                val maxX = ((newZoom - 1f) * size.width * 0.5f).coerceAtLeast(0f)
                                                val maxY = ((newZoom - 1f) * size.height * 0.5f).coerceAtLeast(0f)
                                                zoomScale = newZoom
                                                panOffset = if (newZoom <= 1.01f) {
                                                    Offset.Zero
                                                } else {
                                                    Offset(
                                                        (latestPan.x + p.x).coerceIn(-maxX, maxX),
                                                        (latestPan.y + p.y).coerceIn(-maxY, maxY),
                                                    )
                                                }
                                                event.changes.forEach { it.consume() }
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

                    // Interactive Stickers (legacy compatibility) & Text Overlays
                    if (!showingOriginal && activeTool != EditorTool.Crop && boxSize.width > 0 && boxSize.height > 0) {
                        val density = LocalDensity.current
                        val wPx = boxSize.width.toFloat()
                        val hPx = boxSize.height.toFloat()

                        recipe.stickerLayers.forEach { layer ->
                            val isSelected = selectedStickerId == layer.id
                            InteractiveStickerOverlay(
                                layer = layer,
                                canvasW = wPx,
                                canvasH = hPx,
                                editable = activeTool == EditorTool.Stickers || activeTool == EditorTool.Text,
                                selected = isSelected,
                                onSelect = {
                                    onSelectText(null)
                                    onSelectSticker(layer.id)
                                },
                                onGestureActiveChanged = { isObjectGestureActive = it },
                                onDelete = {
                                    onCommitRecipe(
                                        latestRecipe.copy(
                                            stickerLayers = latestRecipe.stickerLayers.filterNot { it.id == layer.id },
                                        ),
                                    )
                                    onSelectSticker(null)
                                },
                                onTransform = { nx, ny, sc, rot, commit ->
                                    val updated = latestRecipe.copy(
                                        stickerLayers = latestRecipe.stickerLayers.map {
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
                                    onSelectSticker(null)
                                    onSelectText(layer.id)
                                },
                                onEditRequest = { onEditTextRequest(layer) },
                                onDuplicate = { onDuplicateText(layer.id) },
                                onDelete = {
                                    onCommitRecipe(
                                        latestRecipe.copy(
                                            textLayers = latestRecipe.textLayers.filterNot { it.id == layer.id },
                                        ),
                                    )
                                    onSelectText(null)
                                },
                                onGestureActiveChanged = { isObjectGestureActive = it },
                                onTransform = { nx, ny, sc, rot, commit ->
                                    val updated = latestRecipe.copy(
                                        textLayers = latestRecipe.textLayers.map {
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

                    // Crop Interactive Overlay (staged draft rect; never cancels mid-drag)
                    if (!showingOriginal && activeTool == EditorTool.Crop) {
                        CropOverlayCanvas(
                            cropRect = draftCropRect,
                            aspectConstraint = when (recipe.geometry.aspectRatio) {
                                CropAspectRatio.Free -> null
                                CropAspectRatio.Original -> imgRatio
                                else -> recipe.geometry.aspectRatio.ratio
                            },
                            imageAspect = imgRatio,
                            onCropChange = { nextRect -> onDraftCropChange(nextRect) },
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
                        val latestRadius by rememberUpdatedState(activeRadiusNorm)
                        val latestRetouchTool by rememberUpdatedState(retouchTool)
                        val latestDrawColor by rememberUpdatedState(drawColorArgb)
                        val latestDrawOpacity by rememberUpdatedState(drawOpacity)
                        val latestDrawEraser by rememberUpdatedState(drawIsEraser)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeTool, blurMode) {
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
                                                hypot((np.x - last.x).toDouble(), (np.y - last.y).toDouble()) > 0.006
                                            ) {
                                                livePoints.add(np)
                                            }
                                        },
                                        onDragEnd = {
                                            brushCursorPos = null
                                            val pts = livePoints.toList()
                                            livePoints.clear()
                                            if (pts.isNotEmpty()) {
                                                val rec = latestRecipe
                                                when (activeTool) {
                                                    EditorTool.Draw -> {
                                                        val stroke = DrawStroke(
                                                            points = pts,
                                                            colorArgb = latestDrawColor,
                                                            sizeNorm = latestRadius,
                                                            opacity = latestDrawOpacity,
                                                            isEraser = latestDrawEraser,
                                                        )
                                                        onCommitRecipe(rec.copy(drawStrokes = rec.drawStrokes + stroke))
                                                    }
                                                    EditorTool.Retouch -> {
                                                        val stroke = RetouchStroke(
                                                            type = latestRetouchTool,
                                                            points = pts,
                                                            radiusNorm = latestRadius,
                                                            strength = 0.85f,
                                                            feather = 0.65f,
                                                        )
                                                        onCommitRecipe(rec.copy(retouchStrokes = rec.retouchStrokes + stroke))
                                                    }
                                                    EditorTool.Blur -> {
                                                        val stroke = BlurBrushStroke(
                                                            points = pts,
                                                            radiusNorm = rec.blur.brushRadiusNorm,
                                                            strength = rec.blur.brushStrength,
                                                        )
                                                        onCommitRecipe(
                                                            rec.copy(blur = rec.blur.copy(strokes = rec.blur.strokes + stroke)),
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

                // "Original" / brief "Now" comparison indicator badge
                AnimatedVisibility(
                    visible = showingOriginal || showNowBadge,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("comparison_badge"),
                    ) {
                        Text(
                            text = if (showingOriginal) "Original" else "Now",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                // Bottom-right Original / Now control: tap toggles, hold previews Original safely
                if (activeTool != EditorTool.Crop) {
                    val latestToggle by rememberUpdatedState(onToggleOriginal)
                    val latestHold by rememberUpdatedState(onHoldOriginalChanged)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (showingOriginal) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.56f),
                            )
                            .border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = if (showingOriginal) 0.95f else 0.28f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .pointerInput(Unit) {
                                val longPressMs = viewConfiguration.longPressTimeoutMillis
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val releasedBeforeLongPress = withTimeoutOrNull(longPressMs) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                            change.consume()
                                            if (!change.pressed) return@withTimeoutOrNull true
                                        }
                                        @Suppress("UNREACHABLE_CODE")
                                        true
                                    }
                                    if (releasedBeforeLongPress == true) {
                                        latestToggle()
                                    } else {
                                        try {
                                            latestHold(true)
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                change.consume()
                                                if (!change.pressed) break
                                            }
                                        } finally {
                                            latestHold(false)
                                        }
                                    }
                                }
                            }
                            .testTag("before_after_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        BeforeAfterSplitIcon(
                            tint = if (showingOriginal) Color(0xFF111215) else Color.White,
                            size = 19.dp,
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
    onCropChange: (CropRect) -> Unit,
) {
    val latestRect by rememberUpdatedState(cropRect)
    val latestAspect by rememberUpdatedState(aspectConstraint)
    val latestImgAspect by rememberUpdatedState(imageAspect)
    val latestOnChange by rememberUpdatedState(onCropChange)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val nx = down.position.x / w
                    val ny = down.position.y / h
                    val r = latestRect
                    val hitTolX = maxOf(0.08f, 34.dp.toPx() / w)
                    val hitTolY = maxOf(0.08f, 34.dp.toPx() / h)

                    val activeHandle = when {
                        abs(nx - r.left) < hitTolX && abs(ny - r.top) < hitTolY -> CropHandle.TopLeft
                        abs(nx - r.right) < hitTolX && abs(ny - r.top) < hitTolY -> CropHandle.TopRight
                        abs(nx - r.left) < hitTolX && abs(ny - r.bottom) < hitTolY -> CropHandle.BottomLeft
                        abs(nx - r.right) < hitTolX && abs(ny - r.bottom) < hitTolY -> CropHandle.BottomRight
                        abs(nx - r.left) < hitTolX && ny in (r.top - hitTolY * 0.3f)..(r.bottom + hitTolY * 0.3f) -> CropHandle.Left
                        abs(nx - r.right) < hitTolX && ny in (r.top - hitTolY * 0.3f)..(r.bottom + hitTolY * 0.3f) -> CropHandle.Right
                        abs(ny - r.top) < hitTolY && nx in (r.left - hitTolX * 0.3f)..(r.right + hitTolX * 0.3f) -> CropHandle.Top
                        abs(ny - r.bottom) < hitTolY && nx in (r.left - hitTolX * 0.3f)..(r.right + hitTolX * 0.3f) -> CropHandle.Bottom
                        nx in r.left..r.right && ny in r.top..r.bottom -> CropHandle.Move
                        else -> CropHandle.None
                    }

                    if (activeHandle == CropHandle.None) return@awaitEachGesture
                    down.consume()
                    var currentRect = r
                    var prev = down.position

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = (change.position.x - prev.x) / w
                        val dy = (change.position.y - prev.y) / h
                        prev = change.position
                        if (dx != 0f || dy != 0f) {
                            change.consume()
                            currentRect = adjustCropRect(
                                current = currentRect,
                                handle = activeHandle,
                                dx = dx,
                                dy = dy,
                                aspectConstraint = latestAspect,
                                imageAspect = latestImgAspect,
                            )
                            latestOnChange(currentRect)
                        }
                    }
                }
            }
            .testTag("crop_overlay"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val l = cropRect.left * size.width
            val t = cropRect.top * size.height
            val r = cropRect.right * size.width
            val b = cropRect.bottom * size.height
            val rw = r - l
            val rh = b - t

            // Darkened outer mask
            val scrim = Color.Black.copy(alpha = 0.60f)
            drawRect(scrim, Offset.Zero, Size(size.width, t))
            drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
            drawRect(scrim, Offset(0f, t), Size(l, rh))
            drawRect(scrim, Offset(r, t), Size(size.width - r, rh))

            // Rule-of-thirds grid
            val gridColor = Color.White.copy(alpha = 0.38f)
            val gw = 0.9.dp.toPx()
            drawLine(gridColor, Offset(l + rw / 3f, t), Offset(l + rw / 3f, b), gw)
            drawLine(gridColor, Offset(l + rw * 2f / 3f, t), Offset(l + rw * 2f / 3f, b), gw)
            drawLine(gridColor, Offset(l, t + rh / 3f), Offset(r, t + rh / 3f), gw)
            drawLine(gridColor, Offset(l, t + rh * 2f / 3f), Offset(r, t + rh * 2f / 3f), gw)

            // Crisp border
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(l, t),
                size = Size(rw, rh),
                style = Stroke(width = 1.4.dp.toPx()),
            )

            // Prominent corner L-brackets
            val cornerLen = min(22.dp.toPx(), min(rw, rh) * 0.25f)
            val cornerStroke = 3.5.dp.toPx()
            val brackets = Path().apply {
                moveTo(l, t + cornerLen); lineTo(l, t); lineTo(l + cornerLen, t)
                moveTo(r - cornerLen, t); lineTo(r, t); lineTo(r, t + cornerLen)
                moveTo(l, b - cornerLen); lineTo(l, b); lineTo(l + cornerLen, b)
                moveTo(r - cornerLen, b); lineTo(r, b); lineTo(r, b - cornerLen)
            }
            drawPath(brackets, Color.White, style = Stroke(width = cornerStroke, cap = StrokeCap.Round))

            // Edge grab bars
            val barHalf = min(14.dp.toPx(), min(rw, rh) * 0.16f)
            val cx = (l + r) * 0.5f
            val cy = (t + b) * 0.5f
            drawLine(Color.White, Offset(cx - barHalf, t), Offset(cx + barHalf, t), cornerStroke, StrokeCap.Round)
            drawLine(Color.White, Offset(cx - barHalf, b), Offset(cx + barHalf, b), cornerStroke, StrokeCap.Round)
            drawLine(Color.White, Offset(l, cy - barHalf), Offset(l, cy + barHalf), cornerStroke, StrokeCap.Round)
            drawLine(Color.White, Offset(r, cy - barHalf), Offset(r, cy + barHalf), cornerStroke, StrokeCap.Round)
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
    val minSpan = 0.12f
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
        val normAspect = (aspectConstraint / imageAspect.coerceAtLeast(0.1f)).coerceAtLeast(0.05f)
        val cx = (current.left + current.right) * 0.5f
        val cy = (current.top + current.bottom) * 0.5f

        when (handle) {
            CropHandle.Top, CropHandle.Bottom -> {
                var targetH = (b - t).coerceIn(minSpan, 1f)
                var targetW = targetH * normAspect
                if (targetW > 1f) {
                    targetW = 1f
                    targetH = (targetW / normAspect).coerceAtLeast(minSpan)
                }
                l = (cx - targetW * 0.5f).coerceIn(0f, 1f - targetW)
                r = l + targetW
                if (handle == CropHandle.Top) {
                    t = (b - targetH).coerceAtLeast(0f)
                    b = (t + targetH).coerceAtMost(1f)
                } else {
                    b = (t + targetH).coerceAtMost(1f)
                    t = (b - targetH).coerceAtLeast(0f)
                }
            }
            CropHandle.Left, CropHandle.Right -> {
                var targetW = (r - l).coerceIn(minSpan, 1f)
                var targetH = targetW / normAspect
                if (targetH > 1f) {
                    targetH = 1f
                    targetW = (targetH * normAspect).coerceAtLeast(minSpan)
                }
                t = (cy - targetH * 0.5f).coerceIn(0f, 1f - targetH)
                b = t + targetH
                if (handle == CropHandle.Left) {
                    l = (r - targetW).coerceAtLeast(0f)
                    r = (l + targetW).coerceAtMost(1f)
                } else {
                    r = (l + targetW).coerceAtMost(1f)
                    l = (r - targetW).coerceAtLeast(0f)
                }
            }
            CropHandle.TopLeft, CropHandle.TopRight, CropHandle.BottomLeft, CropHandle.BottomRight -> {
                val anchorX = if (handle == CropHandle.TopLeft || handle == CropHandle.BottomLeft) current.right else current.left
                val anchorY = if (handle == CropHandle.TopLeft || handle == CropHandle.TopRight) current.bottom else current.top
                val maxW = if (handle == CropHandle.TopLeft || handle == CropHandle.BottomLeft) anchorX else 1f - anchorX
                val maxH = if (handle == CropHandle.TopLeft || handle == CropHandle.TopRight) anchorY else 1f - anchorY

                var desiredW = if (handle == CropHandle.TopLeft || handle == CropHandle.BottomLeft) anchorX - l else r - anchorX
                var desiredH = desiredW / normAspect
                if (desiredH > maxH) {
                    desiredH = maxH
                    desiredW = desiredH * normAspect
                }
                if (desiredW > maxW) {
                    desiredW = maxW
                    desiredH = desiredW / normAspect
                }
                if (desiredW < minSpan) {
                    desiredW = minSpan.coerceAtMost(maxW)
                    desiredH = (desiredW / normAspect).coerceAtMost(maxH)
                }

                if (handle == CropHandle.TopLeft || handle == CropHandle.BottomLeft) {
                    l = anchorX - desiredW
                    r = anchorX
                } else {
                    l = anchorX
                    r = anchorX + desiredW
                }
                if (handle == CropHandle.TopLeft || handle == CropHandle.TopRight) {
                    t = anchorY - desiredH
                    b = anchorY
                } else {
                    t = anchorY
                    b = anchorY + desiredH
                }
            }
            else -> Unit
        }
    }

    return CropRect(
        left = l.coerceIn(0f, 1f - minSpan),
        top = t.coerceIn(0f, 1f - minSpan),
        right = r.coerceIn(l + minSpan, 1f),
        bottom = b.coerceIn(t + minSpan, 1f),
    )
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
    onGestureActiveChanged: (Boolean) -> Unit,
    onTransform: (Float, Float, Float, Float, Boolean) -> Unit,
) {
    val latestLayer by rememberUpdatedState(layer)
    val latestW by rememberUpdatedState(canvasW)
    val latestH by rememberUpdatedState(canvasH)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnTransform by rememberUpdatedState(onTransform)
    val latestOnGesture by rememberUpdatedState(onGestureActiveChanged)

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
                if (selected) Modifier.border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp)) else Modifier,
            )
            .then(
                if (editable) {
                    Modifier.pointerInput(layer.id, editable) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            latestOnGesture(true)
                            latestOnSelect()
                            var nx = latestLayer.normX
                            var ny = latestLayer.normY
                            var sc = latestLayer.scale
                            var rot = latestLayer.rotationDeg
                            var changed = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) break
                                    val pan = event.calculatePan()
                                    val z = event.calculateZoom()
                                    val r = event.calculateRotation()
                                    if (pan != Offset.Zero || z != 1f || r != 0f) {
                                        val cosR = cos(Math.toRadians(rot.toDouble())).toFloat()
                                        val sinR = sin(Math.toRadians(rot.toDouble())).toFloat()
                                        val worldDx = pan.x * cosR - pan.y * sinR
                                        val worldDy = pan.x * sinR + pan.y * cosR
                                        nx = (nx + worldDx / latestW).coerceIn(0.04f, 0.96f)
                                        ny = (ny + worldDy / latestH).coerceIn(0.04f, 0.96f)
                                        sc = (sc * z).coerceIn(0.4f, 3.2f)
                                        rot = (rot + r) % 360f
                                        event.changes.forEach { it.consume() }
                                        changed = true
                                        latestOnTransform(nx, ny, sc, rot, false)
                                    }
                                }
                            } finally {
                                latestOnGesture(false)
                                if (changed) latestOnTransform(nx, ny, sc, rot, true)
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
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Remove sticker", tint = Color.Black, modifier = Modifier.size(14.dp))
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
    density: Density,
    onSelect: () -> Unit,
    onEditRequest: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
    onTransform: (Float, Float, Float, Float, Boolean) -> Unit,
) {
    val latestLayer by rememberUpdatedState(layer)
    val latestW by rememberUpdatedState(canvasW)
    val latestH by rememberUpdatedState(canvasH)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnEdit by rememberUpdatedState(onEditRequest)
    val latestOnTransform by rememberUpdatedState(onTransform)
    val latestOnGesture by rememberUpdatedState(onGestureActiveChanged)

    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapTimeMs by remember { mutableStateOf(0L) }

    val displayText = EditorFonts.applyTransform(layer.text, layer.textTransform)
    val textSizePx = canvasW * (layer.fontSizeSp / 360f) * layer.scale
    val fontSizeSp = with(density) { textSizePx.toSp() }
    val fontFamily = EditorFonts.composeFontFamily(layer.font)
    val fontWeight = EditorFonts.composeFontWeight(layer.weight)
    val textAlign = when (layer.align) {
        TextAlignOption.Left -> TextAlign.Start
        TextAlignOption.Center -> TextAlign.Center
        TextAlignOption.Right -> TextAlign.End
    }
    val maxWidthDp = with(density) { (canvasW * 0.86f).coerceAtLeast(64f).toDp() }
    val showBg = layer.bgStyle != TextBgStyle.None || layer.effect == TextEffectType.Background
    val padScale = 0.24f + layer.bgPadding.coerceIn(0f, 1f) * 0.65f
    val padXDp = with(density) { (textSizePx * padScale).toDp() }
    val padYDp = with(density) { (textSizePx * padScale * 0.56f).toDp() }
    val bgShape = if (layer.bgStyle == TextBgStyle.Pill) {
        CircleShape
    } else {
        RoundedCornerShape((layer.bgCornerRadius.coerceIn(0f, 1f) * 28f).dp)
    }

    val bgModifier = if (showBg) {
        Modifier
            .clip(bgShape)
            .background(Color(EditorFonts.argbWithAlpha(layer.bgColorArgb, (layer.bgOpacity * layer.opacity).coerceIn(0f, 1f))))
            .padding(horizontal = padXDp, vertical = padYDp)
    } else {
        Modifier
    }

    // Outer unrotated anchor centered cleanly at (normX * canvasW, normY * canvasH)
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (layer.normX * canvasW - measuredSize.width / 2f).roundToInt(),
                    (layer.normY * canvasH - measuredSize.height / 2f).roundToInt(),
                )
            }
            .onSizeChanged { measuredSize = it }
            .graphicsLayer { rotationZ = layer.rotationDeg },
        contentAlignment = Alignment.Center,
    ) {
        // Content box (supports single-tap select, double-tap edit, seamless drag/pinch/rotate)
        Box(
            modifier = Modifier
                .then(
                    if (selected) {
                        Modifier
                            .border(1.3.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    } else {
                        Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    },
                )
                .then(bgModifier)
                .then(
                    if (editable) {
                        Modifier
                            .pointerInput(layer.id, editable) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    latestOnGesture(true)
                                    latestOnSelect()
                                    var nx = latestLayer.normX
                                    var ny = latestLayer.normY
                                    var sc = latestLayer.scale
                                    var rot = latestLayer.rotationDeg
                                    var totalMovedPx = 0f
                                    var changed = false
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.none { it.pressed }) break
                                            val pan = event.calculatePan()
                                            val z = event.calculateZoom()
                                            val r = event.calculateRotation()
                                            if (pan != Offset.Zero || z != 1f || r != 0f) {
                                                totalMovedPx += hypot(pan.x, pan.y)
                                                val cosR = cos(Math.toRadians(rot.toDouble())).toFloat()
                                                val sinR = sin(Math.toRadians(rot.toDouble())).toFloat()
                                                val worldDx = pan.x * cosR - pan.y * sinR
                                                val worldDy = pan.x * sinR + pan.y * cosR
                                                nx = (nx + worldDx / latestW).coerceIn(0.04f, 0.96f)
                                                ny = (ny + worldDy / latestH).coerceIn(0.04f, 0.96f)
                                                sc = (sc * z).coerceIn(0.35f, 4.0f)
                                                rot = (rot + r) % 360f
                                                event.changes.forEach { it.consume() }
                                                changed = totalMovedPx > 3f || abs(z - 1f) > 0.01f || abs(r) > 0.5f
                                                if (changed) {
                                                    latestOnTransform(nx, ny, sc, rot, false)
                                                }
                                            }
                                        }
                                    } finally {
                                        latestOnGesture(false)
                                        if (changed) {
                                            latestOnTransform(nx, ny, sc, rot, true)
                                        } else {
                                            val now = System.currentTimeMillis()
                                            if (now - lastTapTimeMs < 320L) {
                                                lastTapTimeMs = 0L
                                                latestOnEdit()
                                            } else {
                                                lastTapTimeMs = now
                                            }
                                        }
                                    }
                                }
                            }
                    } else {
                        Modifier
                    },
                )
                .testTag("text_layer_${layer.id}"),
        ) {
            StyledTextEffectPreview(
                text = displayText,
                layer = layer,
                textSizePx = textSizePx,
                fontSizeSp = fontSizeSp,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                textAlign = textAlign,
                maxWidthDp = maxWidthDp,
            )
        }

        // Selection Chrome (handles + quick actions — NEVER rendered in exported bitmap)
        if (selected && editable) {
            // Top-center rotation handle
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-34).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFF101216), CircleShape)
                    .pointerInput(layer.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            latestOnGesture(true)
                            var curRot = latestLayer.rotationDeg
                            var prev = down.position
                            var changed = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val dx = ch.position.x - prev.x
                                    val dy = ch.position.y - prev.y
                                    prev = ch.position
                                    if (dx != 0f || dy != 0f) {
                                        ch.consume()
                                        // Dragging handle tangentially rotates smoothly around center
                                        curRot = (curRot + dx * 0.65f) % 360f
                                        changed = true
                                        latestOnTransform(
                                            latestLayer.normX,
                                            latestLayer.normY,
                                            latestLayer.scale,
                                            curRot,
                                            false,
                                        )
                                    }
                                }
                            } finally {
                                latestOnGesture(false)
                                if (changed) {
                                    latestOnTransform(
                                        latestLayer.normX,
                                        latestLayer.normY,
                                        latestLayer.scale,
                                        curRot,
                                        true,
                                    )
                                }
                            }
                        }
                    }
                    .testTag("text_rotate_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Rotate text",
                    tint = Color(0xFF101216),
                    modifier = Modifier.size(16.dp),
                )
            }

            // Bottom-right corner resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 12.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, Color(0xFF101216), CircleShape)
                    .pointerInput(layer.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            latestOnGesture(true)
                            var curScale = latestLayer.scale
                            var prev = down.position
                            var changed = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val dx = ch.position.x - prev.x
                                    val dy = ch.position.y - prev.y
                                    prev = ch.position
                                    val delta = (dx + dy) * 0.0045f
                                    if (abs(delta) > 0.001f) {
                                        ch.consume()
                                        curScale = (curScale + delta).coerceIn(0.35f, 4.0f)
                                        changed = true
                                        latestOnTransform(
                                            latestLayer.normX,
                                            latestLayer.normY,
                                            curScale,
                                            latestLayer.rotationDeg,
                                            false,
                                        )
                                    }
                                }
                            } finally {
                                latestOnGesture(false)
                                if (changed) {
                                    latestOnTransform(
                                        latestLayer.normX,
                                        latestLayer.normY,
                                        curScale,
                                        latestLayer.rotationDeg,
                                        true,
                                    )
                                }
                            }
                        }
                    }
                    .testTag("text_resize_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101216)),
                )
            }

            // Bottom quick-action pill: Edit / Duplicate / Delete
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 38.dp)
                    .clip(CircleShape)
                    .background(Color(0xE614161A))
                    .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditRequest)
                        .testTag("text_edit_chip"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit text", tint = Color.White, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDuplicate)
                        .testTag("text_duplicate_chip"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate text", tint = Color.White, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete)
                        .testTag("text_delete_chip"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Delete text", tint = Color(0xFFFF7A7A), modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun StyledTextEffectPreview(
    text: String,
    layer: TextLayer,
    textSizePx: Float,
    fontSizeSp: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontWeight: androidx.compose.ui.text.font.FontWeight,
    textAlign: TextAlign,
    maxWidthDp: androidx.compose.ui.unit.Dp,
) {
    val baseStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSizeSp,
        fontWeight = fontWeight,
        fontStyle = if (layer.italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (layer.underline) TextDecoration.Underline else TextDecoration.None,
        letterSpacing = layer.letterSpacingEm.em,
        lineHeight = fontSizeSp * layer.lineHeightMultiplier.coerceIn(0.85f, 2.2f),
    )

    val mainColor = Color(EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity))
    val effectColor = Color(EditorFonts.argbWithAlpha(layer.effectColorArgb, (layer.effectIntensity * layer.opacity).coerceIn(0f, 1f)))
    val offMag = textSizePx * 0.14f * (0.25f + layer.effectIntensity * 0.9f)
    val ox = if (abs(layer.shadowOffsetX) < 0.01f) textSizePx * 0.035f else layer.shadowOffsetX * offMag
    val oy = if (abs(layer.shadowOffsetY) < 0.01f) textSizePx * 0.06f else layer.shadowOffsetY * offMag
    val blurPx = (textSizePx * (0.04f + layer.shadowBlur * 0.36f)).coerceAtLeast(1f)
    val strokeW = (textSizePx * (0.03f + layer.outlineThickness * 0.10f)).coerceAtLeast(1.8f)

    val boxMod = Modifier.widthIn(max = maxWidthDp)

    Box(modifier = boxMod) {
        when (layer.effect) {
            TextEffectType.None, TextEffectType.Background -> {
                Text(text = text, color = mainColor, textAlign = textAlign, style = baseStyle)
            }
            TextEffectType.Shadow -> {
                Text(
                    text = text,
                    color = mainColor,
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        shadow = Shadow(color = effectColor, offset = Offset(ox, oy), blurRadius = blurPx),
                    ),
                )
            }
            TextEffectType.Lift -> {
                Text(
                    text = text,
                    color = mainColor,
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = (0.45f + layer.effectIntensity * 0.45f) * layer.opacity),
                            offset = Offset(0f, textSizePx * 0.04f),
                            blurRadius = blurPx * 1.45f,
                        ),
                    ),
                )
            }
            TextEffectType.Hollow -> {
                Text(
                    text = text,
                    color = mainColor,
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        drawStyle = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round),
                    ),
                )
            }
            TextEffectType.Splice -> {
                Text(
                    text = text,
                    color = effectColor,
                    textAlign = textAlign,
                    style = baseStyle,
                    modifier = Modifier.graphicsLayer {
                        translationX = textSizePx * 0.06f + ox * 0.4f
                        translationY = textSizePx * 0.06f + oy * 0.4f
                    },
                )
                Text(
                    text = text,
                    color = mainColor,
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        drawStyle = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round),
                    ),
                )
            }
            TextEffectType.Echo -> {
                val stepX = if (abs(layer.shadowOffsetX) < 0.01f) textSizePx * 0.065f else layer.shadowOffsetX * offMag * 0.65f
                val stepY = if (abs(layer.shadowOffsetY) < 0.01f) textSizePx * 0.055f else layer.shadowOffsetY * offMag * 0.65f
                Text(
                    text = text,
                    color = Color(EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity * 0.28f * layer.effectIntensity)),
                    textAlign = textAlign,
                    style = baseStyle,
                    modifier = Modifier.graphicsLayer { translationX = stepX * 2f; translationY = stepY * 2f },
                )
                Text(
                    text = text,
                    color = Color(EditorFonts.argbWithAlpha(layer.colorArgb, layer.opacity * 0.52f * layer.effectIntensity)),
                    textAlign = textAlign,
                    style = baseStyle,
                    modifier = Modifier.graphicsLayer { translationX = stepX; translationY = stepY },
                )
                Text(text = text, color = mainColor, textAlign = textAlign, style = baseStyle)
            }
            TextEffectType.Glitch -> {
                val shift = textSizePx * (0.03f + layer.effectIntensity * 0.06f)
                Text(
                    text = text,
                    color = Color(EditorFonts.argbWithAlpha(0xFF00F0FF.toInt(), layer.opacity * 0.88f)),
                    textAlign = textAlign,
                    style = baseStyle,
                    modifier = Modifier.graphicsLayer { translationX = -shift },
                )
                Text(
                    text = text,
                    color = Color(EditorFonts.argbWithAlpha(0xFFFF00A8.toInt(), layer.opacity * 0.88f)),
                    textAlign = textAlign,
                    style = baseStyle,
                    modifier = Modifier.graphicsLayer { translationX = shift },
                )
                Text(text = text, color = mainColor, textAlign = textAlign, style = baseStyle)
            }
            TextEffectType.Neon -> {
                val glowArgb = if (layer.effectColorArgb == 0xFF000000.toInt()) layer.colorArgb else layer.effectColorArgb
                val glowColor = Color(EditorFonts.argbWithAlpha(glowArgb, layer.opacity * 0.95f))
                Text(
                    text = text,
                    color = glowColor,
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        shadow = Shadow(color = glowColor, offset = Offset.Zero, blurRadius = blurPx * 2.1f),
                    ),
                )
                Text(
                    text = text,
                    color = Color.White.copy(alpha = layer.opacity),
                    textAlign = textAlign,
                    style = baseStyle.copy(
                        shadow = Shadow(color = glowColor, offset = Offset.Zero, blurRadius = blurPx * 0.9f),
                    ),
                )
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
