package com.agon.app.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.Photo
import com.agon.app.ui.components.rememberLumaHaptics
import com.agon.app.ui.editor.AdjustToolPanel
import com.agon.app.ui.editor.BlurMode
import com.agon.app.ui.editor.BlurToolPanel
import com.agon.app.ui.editor.CropAspectRatio
import com.agon.app.ui.editor.CropToolPanel
import com.agon.app.ui.editor.DrawToolPanel
import com.agon.app.ui.editor.EditRecipe
import com.agon.app.ui.editor.EditorPresets
import com.agon.app.ui.editor.EditorTool
import com.agon.app.ui.editor.ExportConfig
import com.agon.app.ui.editor.ExportOptionsDialog
import com.agon.app.ui.editor.FilterCategory
import com.agon.app.ui.editor.FiltersToolPanel
import com.agon.app.ui.editor.FramePreset
import com.agon.app.ui.editor.FramesToolPanel
import com.agon.app.ui.editor.ImageProcessor
import com.agon.app.ui.editor.LumiAiCapability
import com.agon.app.ui.editor.LumiAiEngine
import com.agon.app.ui.editor.LumiAiToolPanel
import com.agon.app.ui.editor.RetouchToolPanel
import com.agon.app.ui.editor.RetouchToolType
import com.agon.app.ui.editor.SourceImageMeta
import com.agon.app.ui.editor.StickerKind
import com.agon.app.ui.editor.StickerLayer
import com.agon.app.ui.editor.StickersToolPanel
import com.agon.app.ui.editor.StudioPreviewCanvas
import com.agon.app.ui.editor.StudioToolIcon
import com.agon.app.ui.editor.TextInputDialog
import com.agon.app.ui.editor.TextLayer
import com.agon.app.ui.editor.TextToolPanel
import com.agon.app.ui.editor.UnsavedChangesDialog
import com.agon.app.ui.editor.fitCropRectToAspect
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val StudioBackground = Color(0xFF060708)
private val StudioButtonTile = Color(0xFF1A1B20)
private val StudioMutedText = Color(0xFF7D818B)

@Composable
fun PhotoEditorScreen(
    photo: Photo,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberLumaHaptics()

    // Non-destructive edit recipe & Undo/Redo history stack
    var recipe by remember { mutableStateOf(EditRecipe()) }
    val undoStack = remember { mutableStateListOf<EditRecipe>() }
    val redoStack = remember { mutableStateListOf<EditRecipe>() }
    var continuousStartRecipe by remember { mutableStateOf<EditRecipe?>(null) }

    // Loaded bitmaps (preview capped at 1440px, thumbnails at 180px)
    var sourceMeta by remember { mutableStateOf<SourceImageMeta?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var displayBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var originalDisplayBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var thumbBaseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val presetThumbnails = remember { mutableStateMapOf<String, Bitmap>() }

    // Active studio mode & sub-states
    var activeTool by remember { mutableStateOf(EditorTool.Filters) }
    var selectedCategory by remember { mutableStateOf(FilterCategory.Cities) }
    var toggleOriginal by remember { mutableStateOf(false) }
    var holdOriginal by remember { mutableStateOf(false) }

    // Tool-specific transient UI states
    var retouchTool by remember { mutableStateOf(RetouchToolType.Blemish) }
    var retouchRadiusNorm by remember { mutableFloatStateOf(0.042f) }
    var blurMode by remember { mutableStateOf(BlurMode.FullGaussian) }
    var drawColorArgb by remember { mutableStateOf(0xFFFFFFFF.toInt()) }
    var drawSizeNorm by remember { mutableFloatStateOf(0.018f) }
    var drawOpacity by remember { mutableFloatStateOf(1f) }
    var drawIsEraser by remember { mutableStateOf(false) }
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }

    // LumiAI & Dialogs
    var aiBusy by remember { mutableStateOf(false) }
    var aiSummary by remember { mutableStateOf<String?>(null) }
    var aiInfoCapability by remember { mutableStateOf<LumiAiCapability?>(null) }
    var textDialogState by remember { mutableStateOf<Pair<Boolean, TextLayer?>?>(null) } // isNew to existingLayer
    var exportDialogOpen by remember { mutableStateOf(false) }
    var lastExportConfig by remember { mutableStateOf(ExportConfig()) }
    var exporting by remember { mutableStateOf(false) }
    var unsavedDialogOpen by remember { mutableStateOf(false) }

    fun commitRecipe(next: EditRecipe) {
        val base = continuousStartRecipe ?: recipe
        continuousStartRecipe = null
        if (next == base) {
            recipe = next
            return
        }
        if (undoStack.size >= 50) undoStack.removeAt(0)
        undoStack.add(base)
        redoStack.clear()
        recipe = next
    }

    fun updateLiveRecipe(next: EditRecipe) {
        if (continuousStartRecipe == null) {
            continuousStartRecipe = recipe
        }
        recipe = next
    }

    fun finishLiveGesture() {
        val start = continuousStartRecipe ?: return
        continuousStartRecipe = null
        if (recipe != start) {
            if (undoStack.size >= 50) undoStack.removeAt(0)
            undoStack.add(start)
            redoStack.clear()
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        haptics.tick()
        val prev = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(recipe)
        recipe = prev
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        haptics.tick()
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(recipe)
        recipe = next
    }

    fun handleBack() {
        if (recipe.hasEdits) {
            unsavedDialogOpen = true
        } else {
            onClose()
        }
    }

    fun runExport(config: ExportConfig) {
        if (exporting) return
        lastExportConfig = config
        exportDialogOpen = false
        exporting = true
        scope.launch {
            val result = ImageProcessor.exportToMediaStore(
                context = context,
                sourceUri = photo.uri,
                recipe = recipe,
                config = config,
            )
            exporting = false
            result.fold(
                onSuccess = {
                    haptics.confirm()
                    Toast.makeText(context, "Exported to Pictures/Luma", Toast.LENGTH_SHORT).show()
                    onSaved()
                    onClose()
                },
                onFailure = { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Export failed",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }

    BackHandler { handleBack() }

    // Load preview source & thumbnail base once
    LaunchedEffect(photo.uri) {
        sourceMeta = ImageProcessor.loadSourceMeta(context, photo.uri)
        val preview = ImageProcessor.decodeOrientedBitmap(context, photo.uri, maxSidePx = 1440)
        previewSource = preview
        displayBitmap = preview
        originalDisplayBitmap = preview
        thumbBaseBitmap = ImageProcessor.decodeOrientedBitmap(context, photo.uri, maxSidePx = 180)
    }

    // Generate live preset thumbnails for the active category using actual source photo
    LaunchedEffect(thumbBaseBitmap, selectedCategory) {
        val base = thumbBaseBitmap ?: return@LaunchedEffect
        val presets = EditorPresets.presetsForCategory(selectedCategory)
        withContext(Dispatchers.Default) {
            for (preset in presets) {
                if (!presetThumbnails.containsKey(preset.id)) {
                    val thumb = ImageProcessor.renderRecipe(
                        source = base,
                        recipe = EditRecipe(filterId = preset.id),
                        applyCrop = false,
                        includeOverlays = false,
                    )
                    withContext(Dispatchers.Main) {
                        presetThumbnails[preset.id] = thumb
                    }
                }
            }
        }
    }

    // Re-render live edited preview off main thread whenever recipe or crop-mode changes
    val isCropMode = activeTool == EditorTool.Crop
    LaunchedEffect(previewSource, recipe, isCropMode) {
        val src = previewSource ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.Default) {
            ImageProcessor.renderRecipe(
                source = src,
                recipe = recipe,
                applyCrop = !isCropMode,
                includeOverlays = false,
            )
        }
        displayBitmap = rendered
    }

    DisposableEffect(Unit) {
        onDispose {
            presetThumbnails.clear()
        }
    }

    val showingOriginal = toggleOriginal || holdOriginal
    val sourceAspect = remember(previewSource, recipe.geometry.rotationDegrees) {
        val src = previewSource
        if (src != null && src.height > 0) {
            val rot90 = ((recipe.geometry.rotationDegrees % 180) + 180) % 180 != 0
            if (rot90) src.height.toFloat() / src.width.toFloat() else src.width.toFloat() / src.height.toFloat()
        } else {
            1f
        }
    }

    val topToolbar: @Composable () -> Unit = {
        StudioTopBar(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            exporting = exporting,
            exportEnabled = previewSource != null && !exporting,
            onBack = { handleBack() },
            onUndo = { undo() },
            onRedo = { redo() },
            onExportClick = { exportDialogOpen = true },
        )
    }

    val toolControlsPanel: @Composable () -> Unit = {
        AnimatedContent(
            targetState = activeTool,
            transitionSpec = {
                val dur = if (MotionTokens.isStandardMotion) 140 else 210
                fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
            },
            label = "tool-panel",
        ) { tool ->
            when (tool) {
                EditorTool.Filters -> FiltersToolPanel(
                    selectedCategory = selectedCategory,
                    selectedFilterId = recipe.filterId,
                    filterIntensity = recipe.filterIntensity,
                    presetThumbnails = presetThumbnails,
                    onSelectCategory = {
                        haptics.tick()
                        selectedCategory = it
                    },
                    onSelectFilter = { id ->
                        haptics.tick()
                        commitRecipe(
                            recipe.copy(
                                filterId = id,
                                filterIntensity = if (id == "none") 1f else if (recipe.filterId == id) recipe.filterIntensity else 1f,
                            ),
                        )
                    },
                    onIntensityLive = { v -> updateLiveRecipe(recipe.copy(filterIntensity = v)) },
                    onIntensityCommit = { finishLiveGesture() },
                )

                EditorTool.Retouch -> RetouchToolPanel(
                    activeRetouchTool = retouchTool,
                    brushRadiusNorm = retouchRadiusNorm,
                    skinSmoothIntensity = recipe.skinSmoothIntensity,
                    detailSharpenIntensity = recipe.retouchSharpenIntensity,
                    strokeCount = recipe.retouchStrokes.size,
                    onSelectRetouchTool = {
                        haptics.tick()
                        retouchTool = it
                    },
                    onBrushRadiusChange = { retouchRadiusNorm = it },
                    onSmoothLive = { v -> updateLiveRecipe(recipe.copy(skinSmoothIntensity = v)) },
                    onSmoothCommit = { finishLiveGesture() },
                    onDetailLive = { v -> updateLiveRecipe(recipe.copy(retouchSharpenIntensity = v)) },
                    onDetailCommit = { finishLiveGesture() },
                    onClearRetouch = {
                        haptics.tick()
                        commitRecipe(recipe.copy(retouchStrokes = emptyList()))
                    },
                )

                EditorTool.Adjust -> AdjustToolPanel(
                    adjustments = recipe.adjustments,
                    onLiveAdjust = { adj -> updateLiveRecipe(recipe.copy(adjustments = adj)) },
                    onCommitAdjust = { adj ->
                        continuousStartRecipe = continuousStartRecipe ?: recipe
                        commitRecipe(recipe.copy(adjustments = adj))
                    },
                )

                EditorTool.LumiAI -> LumiAiToolPanel(
                    isBusy = aiBusy,
                    lastSummary = aiSummary,
                    onRunFeature = { cap ->
                        val src = previewSource ?: return@LumiAiToolPanel
                        if (!cap.isSupportedOnDevice) {
                            aiInfoCapability = cap
                            return@LumiAiToolPanel
                        }
                        if (aiBusy) return@LumiAiToolPanel
                        aiBusy = true
                        scope.launch {
                            val report = LumiAiEngine.analyzeAndCompute(src, cap.id)
                            aiBusy = false
                            aiSummary = report.summary
                            haptics.confirm()
                            val cur = recipe.adjustments
                            commitRecipe(
                                recipe.copy(
                                    adjustments = cur.copy(
                                        exposure = (cur.exposure + report.exposureDelta).coerceIn(-1f, 1f),
                                        contrast = (cur.contrast + report.contrastDelta).coerceIn(-1f, 1f),
                                        shadows = (cur.shadows + report.shadowDelta).coerceIn(-1f, 1f),
                                        highlights = (cur.highlights + report.highlightDelta).coerceIn(-1f, 1f),
                                        temperature = (cur.temperature + report.tempDelta).coerceIn(-1f, 1f),
                                        tint = (cur.tint + report.tintDelta).coerceIn(-1f, 1f),
                                        saturation = (cur.saturation + report.saturationDelta).coerceIn(-1f, 1f),
                                        clarity = (cur.clarity + report.clarityDelta).coerceIn(0f, 1f),
                                    ),
                                ),
                            )
                        }
                    },
                    onJumpToManualRetouch = {
                        haptics.tick()
                        retouchTool = RetouchToolType.ObjectErase
                        activeTool = EditorTool.Retouch
                    },
                )

                EditorTool.Stickers -> StickersToolPanel(
                    selectedSticker = recipe.stickerLayers.firstOrNull { it.id == selectedStickerId },
                    onAddEmoji = { emoji ->
                        haptics.tap()
                        val layer = StickerLayer(kind = StickerKind.Emoji, content = emoji)
                        selectedStickerId = layer.id
                        commitRecipe(recipe.copy(stickerLayers = recipe.stickerLayers + layer))
                    },
                    onAddShape = { shapeId, tint ->
                        haptics.tap()
                        val layer = StickerLayer(kind = StickerKind.Shape, content = shapeId, tintArgb = tint)
                        selectedStickerId = layer.id
                        commitRecipe(recipe.copy(stickerLayers = recipe.stickerLayers + layer))
                    },
                    onUpdateSelectedLive = { updated ->
                        updateLiveRecipe(
                            recipe.copy(
                                stickerLayers = recipe.stickerLayers.map { if (it.id == updated.id) updated else it },
                            ),
                        )
                    },
                    onUpdateSelectedCommit = { updated ->
                        commitRecipe(
                            recipe.copy(
                                stickerLayers = recipe.stickerLayers.map { if (it.id == updated.id) updated else it },
                            ),
                        )
                    },
                    onDeleteSelected = {
                        val id = selectedStickerId ?: return@StickersToolPanel
                        selectedStickerId = null
                        commitRecipe(recipe.copy(stickerLayers = recipe.stickerLayers.filterNot { it.id == id }))
                    },
                )

                EditorTool.Text -> TextToolPanel(
                    selectedText = recipe.textLayers.firstOrNull { it.id == selectedTextId },
                    onAddTextClick = { textDialogState = true to null },
                    onEditTextClick = { layer -> textDialogState = false to layer },
                    onUpdateSelectedLive = { updated ->
                        updateLiveRecipe(
                            recipe.copy(
                                textLayers = recipe.textLayers.map { if (it.id == updated.id) updated else it },
                            ),
                        )
                    },
                    onUpdateSelectedCommit = { updated ->
                        commitRecipe(
                            recipe.copy(
                                textLayers = recipe.textLayers.map { if (it.id == updated.id) updated else it },
                            ),
                        )
                    },
                    onDeleteSelected = {
                        val id = selectedTextId ?: return@TextToolPanel
                        selectedTextId = null
                        commitRecipe(recipe.copy(textLayers = recipe.textLayers.filterNot { it.id == id }))
                    },
                )

                EditorTool.Crop -> CropToolPanel(
                    geometry = recipe.geometry,
                    sourceAspect = sourceAspect,
                    onRotateLeft = {
                        haptics.tick()
                        val nextRot = (recipe.geometry.rotationDegrees - 90 + 360) % 360
                        commitRecipe(recipe.copy(geometry = recipe.geometry.copy(rotationDegrees = nextRot)))
                    },
                    onRotateRight = {
                        haptics.tick()
                        val nextRot = (recipe.geometry.rotationDegrees + 90) % 360
                        commitRecipe(recipe.copy(geometry = recipe.geometry.copy(rotationDegrees = nextRot)))
                    },
                    onFlipH = {
                        haptics.tick()
                        commitRecipe(recipe.copy(geometry = recipe.geometry.copy(flipHorizontal = !recipe.geometry.flipHorizontal)))
                    },
                    onFlipV = {
                        haptics.tick()
                        commitRecipe(recipe.copy(geometry = recipe.geometry.copy(flipVertical = !recipe.geometry.flipVertical)))
                    },
                    onSelectAspect = { aspect ->
                        haptics.tick()
                        val target = when (aspect) {
                            CropAspectRatio.Free -> null
                            CropAspectRatio.Original -> sourceAspect
                            else -> aspect.ratio
                        }
                        val nextRect = fitCropRectToAspect(target, sourceAspect)
                        commitRecipe(
                            recipe.copy(
                                geometry = recipe.geometry.copy(aspectRatio = aspect, cropRect = nextRect),
                            ),
                        )
                    },
                    onStraightenLive = { deg ->
                        updateLiveRecipe(recipe.copy(geometry = recipe.geometry.copy(straightenDegrees = deg)))
                    },
                    onStraightenCommit = { finishLiveGesture() },
                    onResetGeometry = {
                        haptics.tick()
                        commitRecipe(recipe.copy(geometry = com.agon.app.ui.editor.GeometryEdit()))
                    },
                )

                EditorTool.Draw -> DrawToolPanel(
                    colorArgb = drawColorArgb,
                    sizeNorm = drawSizeNorm,
                    opacity = drawOpacity,
                    isEraser = drawIsEraser,
                    strokeCount = recipe.drawStrokes.size,
                    onColorChange = { drawColorArgb = it },
                    onSizeChange = { drawSizeNorm = it },
                    onOpacityChange = { drawOpacity = it },
                    onEraserToggle = { drawIsEraser = it },
                    onUndoStroke = {
                        if (recipe.drawStrokes.isNotEmpty()) {
                            haptics.tick()
                            commitRecipe(recipe.copy(drawStrokes = recipe.drawStrokes.dropLast(1)))
                        }
                    },
                    onClearStrokes = {
                        haptics.tick()
                        commitRecipe(recipe.copy(drawStrokes = emptyList()))
                    },
                )

                EditorTool.Frames -> FramesToolPanel(
                    frame = recipe.frame,
                    onSelectPreset = { preset ->
                        haptics.tick()
                        commitRecipe(
                            recipe.copy(
                                frame = recipe.frame.copy(
                                    preset = preset,
                                    colorArgb = if (preset == FramePreset.FilmBorder) 0xFF000000.toInt() else recipe.frame.colorArgb,
                                ),
                            ),
                        )
                    },
                    onFrameLive = { nextFrame -> updateLiveRecipe(recipe.copy(frame = nextFrame)) },
                    onFrameCommit = { nextFrame -> commitRecipe(recipe.copy(frame = nextFrame)) },
                )

                EditorTool.Blur -> BlurToolPanel(
                    mode = blurMode,
                    blur = recipe.blur,
                    onModeChange = { blurMode = it },
                    onBlurLive = { nextBlur -> updateLiveRecipe(recipe.copy(blur = nextBlur)) },
                    onBlurCommit = { nextBlur -> commitRecipe(recipe.copy(blur = nextBlur)) },
                    onClearBrush = {
                        haptics.tick()
                        commitRecipe(recipe.copy(blur = recipe.blur.copy(strokes = emptyList())))
                    },
                )
            }
        }
    }

    val bottomToolbar: @Composable () -> Unit = {
        StudioBottomToolbar(
            activeTool = activeTool,
            onSelectTool = { tool ->
                haptics.tick()
                activeTool = tool
                if (tool != EditorTool.Stickers) selectedStickerId = null
                if (tool != EditorTool.Text) selectedTextId = null
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
    ) {
        val isLandscapeStudio = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isLandscapeStudio) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                topToolbar()
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    StudioPreviewCanvas(
                        displayBitmap = displayBitmap,
                        originalBitmap = originalDisplayBitmap,
                        recipe = recipe,
                        activeTool = activeTool,
                        showingOriginal = showingOriginal,
                        retouchTool = retouchTool,
                        retouchRadiusNorm = retouchRadiusNorm,
                        blurMode = blurMode,
                        drawColorArgb = drawColorArgb,
                        drawSizeNorm = drawSizeNorm,
                        drawOpacity = drawOpacity,
                        drawIsEraser = drawIsEraser,
                        selectedStickerId = selectedStickerId,
                        selectedTextId = selectedTextId,
                        onSelectSticker = { selectedStickerId = it },
                        onSelectText = { selectedTextId = it },
                        onEditTextRequest = { layer -> textDialogState = false to layer },
                        onToggleOriginal = { toggleOriginal = !toggleOriginal },
                        onHoldOriginalChanged = { holdOriginal = it },
                        onLiveRecipeChange = { updateLiveRecipe(it) },
                        onCommitRecipe = { commitRecipe(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Spacer(Modifier.weight(1f))
                        toolControlsPanel()
                        bottomToolbar()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                topToolbar()

                StudioPreviewCanvas(
                    displayBitmap = displayBitmap,
                    originalBitmap = originalDisplayBitmap,
                    recipe = recipe,
                    activeTool = activeTool,
                    showingOriginal = showingOriginal,
                    retouchTool = retouchTool,
                    retouchRadiusNorm = retouchRadiusNorm,
                    blurMode = blurMode,
                    drawColorArgb = drawColorArgb,
                    drawSizeNorm = drawSizeNorm,
                    drawOpacity = drawOpacity,
                    drawIsEraser = drawIsEraser,
                    selectedStickerId = selectedStickerId,
                    selectedTextId = selectedTextId,
                    onSelectSticker = { selectedStickerId = it },
                    onSelectText = { selectedTextId = it },
                    onEditTextRequest = { layer -> textDialogState = false to layer },
                    onToggleOriginal = { toggleOriginal = !toggleOriginal },
                    onHoldOriginalChanged = { holdOriginal = it },
                    onLiveRecipeChange = { updateLiveRecipe(it) },
                    onCommitRecipe = { commitRecipe(it) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                toolControlsPanel()
                bottomToolbar()
            }
        }
    }

    // Text Add/Edit Modal
    textDialogState?.let { (isNew, existing) ->
        TextInputDialog(
            initialText = existing?.text.orEmpty(),
            isEditing = !isNew && existing != null,
            onDismiss = { textDialogState = null },
            onConfirm = { entered ->
                textDialogState = null
                if (isNew || existing == null) {
                    val layer = TextLayer(text = entered)
                    selectedTextId = layer.id
                    commitRecipe(recipe.copy(textLayers = recipe.textLayers + layer))
                } else {
                    commitRecipe(
                        recipe.copy(
                            textLayers = recipe.textLayers.map {
                                if (it.id == existing.id) it.copy(text = entered) else it
                            },
                        ),
                    )
                }
            },
        )
    }

    // Export Options Modal
    if (exportDialogOpen) {
        ExportOptionsDialog(
            sourceMeta = sourceMeta,
            initialConfig = lastExportConfig,
            onDismiss = { exportDialogOpen = false },
            onExport = { cfg -> runExport(cfg) },
        )
    }

    // Unsaved Changes Prompt
    if (unsavedDialogOpen) {
        UnsavedChangesDialog(
            onDiscard = {
                unsavedDialogOpen = false
                onClose()
            },
            onContinue = { unsavedDialogOpen = false },
            onSaveAndExit = {
                unsavedDialogOpen = false
                exportDialogOpen = true
            },
        )
    }

    // LumiAI Modular Capability Boundary Dialog
    aiInfoCapability?.let { cap ->
        AlertDialog(
            onDismissRequest = { aiInfoCapability = null },
            title = { Text(cap.title) },
            text = {
                Text(
                    "${cap.statusNote ?: cap.subtitle}. LUMA keeps your photos private on-device and never silently uploads them.",
                )
            },
            confirmButton = {
                TextButton(onClick = { aiInfoCapability = null }) { Text("OK") }
            },
        )
    }
}

@Composable
private fun StudioTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    exporting: Boolean,
    exportEnabled: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExportClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioSquareTopButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                enabled = true,
                onClick = onBack,
                testTag = "editor_back_button",
            )
            StudioSquareTopButton(
                icon = Icons.AutoMirrored.Outlined.Undo,
                contentDescription = "Undo",
                enabled = canUndo,
                onClick = onUndo,
                testTag = "editor_undo_button",
            )
            StudioSquareTopButton(
                icon = Icons.AutoMirrored.Outlined.Redo,
                contentDescription = "Redo",
                enabled = canRedo,
                onClick = onRedo,
                testTag = "editor_redo_button",
            )
        }

        val exportInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .pressScale(interactionSource = exportInteraction, pressedScale = 0.94f)
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (exportEnabled) Color.White else Color.White.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = exportInteraction,
                    indication = null,
                    enabled = exportEnabled,
                    onClick = onExportClick,
                )
                .padding(horizontal = 18.dp)
                .testTag("editor_export_button"),
            contentAlignment = Alignment.Center,
        ) {
            if (exporting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF101114),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Exporting",
                        color = Color(0xFF101114),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Text(
                    text = "Export",
                    color = Color(0xFF101114),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun StudioSquareTopButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val interaction = remember { MutableInteractionSource() }
    val tint by animateColorAsState(
        targetValue = if (enabled) Color.White else Color(0xFF4F535D),
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "top-btn-tint",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource = interaction, pressedScale = 0.90f)
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(StudioButtonTile)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun StudioBottomToolbar(
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(EditorTool.entries, key = { it.name }) { tool ->
            val selected = tool == activeTool
            val tint by animateColorAsState(
                targetValue = if (selected) Color.White else StudioMutedText,
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "tool-tint",
            )
            val interaction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .minimumInteractiveComponentSize()
                    .pressScale(interactionSource = interaction, pressedScale = 0.92f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = { onSelectTool(tool) },
                    )
                    .padding(vertical = 6.dp)
                    .testTag("editor_tool_${tool.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StudioToolIcon(
                    tool = tool,
                    tint = tint,
                    size = 23.dp,
                )
                Text(
                    text = tool.label,
                    color = tint,
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}
