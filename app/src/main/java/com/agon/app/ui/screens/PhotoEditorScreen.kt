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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.alpha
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
import com.agon.app.ui.editor.CropRect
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
import com.agon.app.ui.editor.GeometryEdit
import com.agon.app.ui.editor.ImageProcessor
import com.agon.app.ui.editor.LayerReorderAction
import com.agon.app.ui.editor.LocalImageAnalyzer
import com.agon.app.ui.editor.LumiAiCapability
import com.agon.app.ui.editor.LumiAiEngine
import com.agon.app.ui.editor.LumiAiProcessingState
import com.agon.app.ui.editor.LumiAiRequest
import com.agon.app.ui.editor.LumiAiToolPanel
import com.agon.app.ui.editor.LumiAiUploadConsentDialog
import com.agon.app.ui.editor.RetouchToolPanel
import com.agon.app.ui.editor.RetouchToolType
import com.agon.app.ui.editor.SourceImageMeta
import com.agon.app.ui.editor.StickersComingSoonPanel
import com.agon.app.ui.editor.StudioPreviewCanvas
import com.agon.app.ui.editor.StudioToolIcon
import com.agon.app.ui.editor.TextInputDialog
import com.agon.app.ui.editor.TextLayer
import com.agon.app.ui.editor.TextTemplateKind
import com.agon.app.ui.editor.TextToolPanel
import com.agon.app.ui.editor.UnsavedChangesDialog
import com.agon.app.ui.editor.fitCropRectToAspect
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

    // Active studio mode & comparison states
    var activeTool by remember { mutableStateOf(EditorTool.Filters) }
    var previousNonCropTool by remember { mutableStateOf(EditorTool.Filters) }
    var selectedCategory by remember { mutableStateOf(FilterCategory.Cities) }
    var toggleOriginal by remember { mutableStateOf(false) }
    var holdOriginal by remember { mutableStateOf(false) }

    // Staged Crop workflow (Apply commits ONE undo step; Cancel restores pre-crop geometry)
    var preCropGeometry by remember { mutableStateOf<GeometryEdit?>(null) }
    var draftGeometry by remember { mutableStateOf(GeometryEdit()) }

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

    // LumiAI API-ready states
    var aiPromptText by remember { mutableStateOf("") }
    var aiProcessingState by remember { mutableStateOf<LumiAiProcessingState>(LumiAiProcessingState.Idle) }
    var aiJob by remember { mutableStateOf<Job?>(null) }
    var lastAiCapability by remember { mutableStateOf<LumiAiCapability?>(null) }
    var aiConsentCapability by remember { mutableStateOf<LumiAiCapability?>(null) }
    var aiInfoCapability by remember { mutableStateOf<LumiAiCapability?>(null) }
    var aiCompareShowBefore by remember { mutableStateOf(false) }

    // Dialogs
    var textDialogState by remember { mutableStateOf<TextLayer?>(null) }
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

    fun enterCropMode() {
        if (activeTool != EditorTool.Crop) {
            previousNonCropTool = activeTool
            preCropGeometry = recipe.geometry
            draftGeometry = recipe.geometry
            selectedStickerId = null
            selectedTextId = null
            activeTool = EditorTool.Crop
        }
    }

    fun cancelCropMode() {
        haptics.tick()
        preCropGeometry?.let { saved ->
            draftGeometry = saved
        }
        preCropGeometry = null
        activeTool = previousNonCropTool
    }

    fun applyCropMode() {
        haptics.confirm()
        val committed = draftGeometry
        val originalGeo = preCropGeometry
        preCropGeometry = null
        if (originalGeo != null && committed != originalGeo) {
            commitRecipe(recipe.copy(geometry = committed))
        }
        activeTool = previousNonCropTool
    }

    fun selectTool(tool: EditorTool) {
        haptics.tick()
        if (tool == EditorTool.Crop) {
            enterCropMode()
            return
        }
        if (activeTool == EditorTool.Crop) {
            // Leaving crop without tapping Apply discards unapplied draft cleanly
            preCropGeometry = null
        }
        activeTool = tool
        if (tool != EditorTool.Stickers) selectedStickerId = null
        if (tool != EditorTool.Text) selectedTextId = null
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

    fun duplicateTextLayer(id: String) {
        val src = recipe.textLayers.firstOrNull { it.id == id } ?: return
        val copy = src.copy(
            id = java.util.UUID.randomUUID().toString(),
            normX = (src.normX + 0.04f).coerceIn(0.08f, 0.92f),
            normY = (src.normY + 0.05f).coerceIn(0.08f, 0.92f),
        )
        haptics.tap()
        selectedTextId = copy.id
        commitRecipe(recipe.copy(textLayers = recipe.textLayers + copy))
    }

    fun reorderSelectedText(action: LayerReorderAction) {
        val id = selectedTextId ?: return
        val list = recipe.textLayers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val item = list.removeAt(idx)
        val target = when (action) {
            LayerReorderAction.ToFront -> list.size
            LayerReorderAction.Forward -> (idx + 1).coerceAtMost(list.size)
            LayerReorderAction.Backward -> (idx - 1).coerceAtLeast(0)
            LayerReorderAction.ToBack -> 0
        }
        list.add(target, item)
        haptics.tick()
        commitRecipe(recipe.copy(textLayers = list))
    }

    fun runLocalAi(cap: LumiAiCapability) {
        val src = displayBitmap ?: previewSource ?: return
        lastAiCapability = cap
        aiJob?.cancel()
        aiCompareShowBefore = false
        aiJob = scope.launch {
            aiProcessingState = LumiAiProcessingState.Processing(cap.id, "Analyzing photo histogram locally…")
            try {
                val report = LocalImageAnalyzer.analyzeAndCompute(src, cap.id)
                haptics.confirm()
                aiProcessingState = LumiAiProcessingState.Completed(
                    feature = cap.id,
                    summary = report.summary,
                    adjustmentReport = report,
                )
            } catch (_: CancellationException) {
                aiProcessingState = LumiAiProcessingState.Cancelled(cap.id)
            } catch (t: Throwable) {
                aiProcessingState = LumiAiProcessingState.Failed(
                    feature = cap.id,
                    message = t.message ?: "Local analysis failed",
                )
            }
        }
    }

    fun runRemoteAi(cap: LumiAiCapability) {
        val src = displayBitmap ?: previewSource ?: return
        val provider = LumiAiEngine.activeProvider
        if (!provider.isConfigured) {
            aiProcessingState = LumiAiProcessingState.Failed(
                feature = cap.id,
                message = "No API provider configured. Attach your LumiAiProviderConfig to enable ${cap.title}.",
                isConfigurationIssue = true,
            )
            return
        }
        lastAiCapability = cap
        aiJob?.cancel()
        aiCompareShowBefore = false
        aiJob = scope.launch {
            try {
                aiProcessingState = LumiAiProcessingState.PreparingImage(cap.id)
                val (bytes, dims) = LumiAiEngine.prepareUploadBytes(
                    bitmap = src,
                    maxSidePx = provider.config.maxUploadSidePx,
                    jpegQuality = provider.config.uploadJpegQuality,
                )
                val request = LumiAiRequest(
                    feature = cap.id,
                    prompt = aiPromptText.trim(),
                    imageBytes = bytes,
                    width = dims.first,
                    height = dims.second,
                )
                aiProcessingState = LumiAiProcessingState.Uploading(cap.id, progress = null)
                val result = provider.execute(request) { nextState ->
                    aiProcessingState = nextState
                }
                result.fold(
                    onSuccess = { response ->
                        val saved = response.outputImageBytes?.let { outBytes ->
                            aiProcessingState = LumiAiProcessingState.DownloadingResult(cap.id)
                            LumiAiEngine.saveResultBitmap(context, outBytes)
                        }
                        haptics.confirm()
                        aiProcessingState = LumiAiProcessingState.Completed(
                            feature = cap.id,
                            summary = response.summary,
                            previewBitmap = saved?.first,
                            savedResultPath = saved?.second,
                            adjustmentReport = response.suggestedAdjustments,
                        )
                    },
                    onFailure = { err ->
                        aiProcessingState = LumiAiProcessingState.Failed(
                            feature = cap.id,
                            message = err.message ?: "Provider request failed",
                            isConfigurationIssue = err is IllegalStateException,
                        )
                    },
                )
            } catch (_: CancellationException) {
                aiProcessingState = LumiAiProcessingState.Cancelled(cap.id)
            } catch (t: Throwable) {
                aiProcessingState = LumiAiProcessingState.Failed(
                    feature = cap.id,
                    message = t.message ?: "AI request failed",
                )
            }
        }
    }

    fun applyPendingAiResult() {
        val completed = aiProcessingState as? LumiAiProcessingState.Completed ?: return
        haptics.confirm()
        val cur = recipe.adjustments
        val next = when {
            completed.savedResultPath != null -> recipe.copy(aiResultPath = completed.savedResultPath)
            completed.adjustmentReport != null -> {
                val r = completed.adjustmentReport
                recipe.copy(
                    adjustments = cur.copy(
                        exposure = (cur.exposure + r.exposureDelta).coerceIn(-1f, 1f),
                        contrast = (cur.contrast + r.contrastDelta).coerceIn(-1f, 1f),
                        shadows = (cur.shadows + r.shadowDelta).coerceIn(-1f, 1f),
                        highlights = (cur.highlights + r.highlightDelta).coerceIn(-1f, 1f),
                        temperature = (cur.temperature + r.tempDelta).coerceIn(-1f, 1f),
                        tint = (cur.tint + r.tintDelta).coerceIn(-1f, 1f),
                        saturation = (cur.saturation + r.saturationDelta).coerceIn(-1f, 1f),
                        clarity = (cur.clarity + r.clarityDelta).coerceIn(0f, 1f),
                    ),
                )
            }
            else -> recipe
        }
        commitRecipe(next)
        aiCompareShowBefore = false
        aiProcessingState = LumiAiProcessingState.Idle
    }

    fun handleBack() {
        if (activeTool == EditorTool.Crop) {
            cancelCropMode()
            return
        }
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
                    Toast.makeText(context, err.message ?: "Export failed", Toast.LENGTH_SHORT).show()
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

    // Generate live preset thumbnails for active category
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

    // Re-render live preview off main thread whenever recipe or crop-mode draft changes
    val isCropMode = activeTool == EditorTool.Crop
    val renderRecipeState = if (isCropMode) recipe.copy(geometry = draftGeometry) else recipe
    LaunchedEffect(previewSource, renderRecipeState, isCropMode) {
        val src = previewSource ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.Default) {
            ImageProcessor.renderRecipe(
                source = src,
                recipe = renderRecipeState,
                applyCrop = !isCropMode,
                includeOverlays = false,
                context = context,
            )
        }
        displayBitmap = rendered
    }

    DisposableEffect(Unit) {
        onDispose {
            aiJob?.cancel()
            presetThumbnails.clear()
            LumiAiEngine.cleanupTempResults(context)
        }
    }

    // Determine effective preview bitmap (including LumiAI result comparison)
    val completedAi = aiProcessingState as? LumiAiProcessingState.Completed
    val aiPreviewBmp = if (!aiCompareShowBefore) completedAi?.previewBitmap else null
    val effectiveDisplayBitmap = aiPreviewBmp ?: displayBitmap
    val showingOriginal = toggleOriginal || holdOriginal || (aiCompareShowBefore && completedAi != null)

    val sourceAspect = remember(previewSource, draftGeometry.rotationDegrees, recipe.geometry.rotationDegrees, isCropMode) {
        val src = previewSource
        if (src != null && src.height > 0) {
            val rotDeg = if (isCropMode) draftGeometry.rotationDegrees else recipe.geometry.rotationDegrees
            val rot90 = ((rotDeg % 180) + 180) % 180 != 0
            if (rot90) src.height.toFloat() / src.width.toFloat() else src.width.toFloat() / src.height.toFloat()
        } else {
            1f
        }
    }

    // Unified 4-part bottom-dock layout across ALL orientations and screen sizes:
    // 1. Top toolbar
    // 2. Centered main photo preview
    // 3. Contextual bottom tool panel
    // 4. Horizontally scrollable bottom navigation bar
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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

        StudioPreviewCanvas(
            displayBitmap = effectiveDisplayBitmap,
            originalBitmap = originalDisplayBitmap,
            recipe = renderRecipeState,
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
            draftCropRect = draftGeometry.cropRect,
            onDraftCropChange = { nextRect -> draftGeometry = draftGeometry.copy(cropRect = nextRect) },
            onSelectSticker = { selectedStickerId = it },
            onSelectText = { selectedTextId = it },
            onDuplicateText = { duplicateTextLayer(it) },
            onEditTextRequest = { layer -> textDialogState = layer },
            onToggleOriginal = { toggleOriginal = !toggleOriginal },
            onHoldOriginalChanged = { holdOriginal = it },
            onLiveRecipeChange = { updateLiveRecipe(it) },
            onCommitRecipe = { commitRecipe(it) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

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
                    promptText = aiPromptText,
                    processingState = aiProcessingState,
                    providerConfigured = LumiAiEngine.activeProvider.isConfigured,
                    providerName = LumiAiEngine.activeProvider.providerDisplayName,
                    isComparingAi = aiCompareShowBefore,
                    onPromptChange = { aiPromptText = it },
                    onRunFeature = { cap ->
                        if (cap.isLocalOnDevice) {
                            runLocalAi(cap)
                        } else if (!LumiAiEngine.activeProvider.isConfigured) {
                            aiInfoCapability = cap
                            aiProcessingState = LumiAiProcessingState.Failed(
                                feature = cap.id,
                                message = cap.statusNote ?: "Configure LumiAiProviderConfig to enable ${cap.title}.",
                                isConfigurationIssue = true,
                            )
                        } else {
                            // Explicit consent dialog BEFORE any external image upload
                            aiConsentCapability = cap
                        }
                    },
                    onCancelProcessing = {
                        aiJob?.cancel()
                    },
                    onCompareToggle = {
                        aiCompareShowBefore = !aiCompareShowBefore
                    },
                    onApplyResult = { applyPendingAiResult() },
                    onDiscardResult = {
                        aiCompareShowBefore = false
                        aiProcessingState = LumiAiProcessingState.Idle
                    },
                    onRetryLast = {
                        val cap = lastAiCapability ?: return@LumiAiToolPanel
                        if (cap.isLocalOnDevice) runLocalAi(cap) else aiConsentCapability = cap
                    },
                    onJumpToManualRetouch = {
                        haptics.tick()
                        retouchTool = RetouchToolType.ObjectErase
                        selectTool(EditorTool.Retouch)
                    },
                )

                EditorTool.Stickers -> StickersComingSoonPanel()

                EditorTool.Text -> TextToolPanel(
                    selectedText = recipe.textLayers.firstOrNull { it.id == selectedTextId },
                    onCreateTemplate = { kind ->
                        haptics.tap()
                        val layer = TextLayer.fromTemplate(kind, recipe.textLayers.size)
                        selectedTextId = layer.id
                        commitRecipe(recipe.copy(textLayers = recipe.textLayers + layer))
                    },
                    onEditTextClick = { layer -> textDialogState = layer },
                    onDuplicateSelected = {
                        val id = selectedTextId ?: return@TextToolPanel
                        duplicateTextLayer(id)
                    },
                    onDeleteSelected = {
                        val id = selectedTextId ?: return@TextToolPanel
                        selectedTextId = null
                        commitRecipe(recipe.copy(textLayers = recipe.textLayers.filterNot { it.id == id }))
                    },
                    onReorderSelected = { action -> reorderSelectedText(action) },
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
                )

                EditorTool.Crop -> CropToolPanel(
                    geometry = draftGeometry,
                    draftCropRect = draftGeometry.cropRect,
                    onRotateLeft = {
                        haptics.tick()
                        val nextRot = (draftGeometry.rotationDegrees - 90 + 360) % 360
                        draftGeometry = draftGeometry.copy(rotationDegrees = nextRot)
                    },
                    onRotateRight = {
                        haptics.tick()
                        val nextRot = (draftGeometry.rotationDegrees + 90) % 360
                        draftGeometry = draftGeometry.copy(rotationDegrees = nextRot)
                    },
                    onFlipH = {
                        haptics.tick()
                        draftGeometry = draftGeometry.copy(flipHorizontal = !draftGeometry.flipHorizontal)
                    },
                    onFlipV = {
                        haptics.tick()
                        draftGeometry = draftGeometry.copy(flipVertical = !draftGeometry.flipVertical)
                    },
                    onSelectAspect = { aspect ->
                        haptics.tick()
                        val target = when (aspect) {
                            CropAspectRatio.Free -> null
                            CropAspectRatio.Original -> sourceAspect
                            else -> aspect.ratio
                        }
                        val nextRect = fitCropRectToAspect(target, sourceAspect)
                        draftGeometry = draftGeometry.copy(aspectRatio = aspect, cropRect = nextRect)
                    },
                    onStraightenLive = { deg ->
                        draftGeometry = draftGeometry.copy(straightenDegrees = deg)
                    },
                    onStraightenCommit = { },
                    onCancelCrop = { cancelCropMode() },
                    onResetCrop = {
                        haptics.tick()
                        draftGeometry = GeometryEdit()
                    },
                    onApplyCrop = { applyCropMode() },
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

        StudioBottomToolbar(
            activeTool = activeTool,
            onSelectTool = { selectTool(it) },
        )
    }

    // Text Content Edit Modal (opened via double-tap or Edit button)
    textDialogState?.let { existing ->
        TextInputDialog(
            initialText = existing.text,
            isEditing = true,
            onDismiss = { textDialogState = null },
            onConfirm = { entered ->
                textDialogState = null
                commitRecipe(
                    recipe.copy(
                        textLayers = recipe.textLayers.map {
                            if (it.id == existing.id) it.copy(text = entered) else it
                        },
                    ),
                )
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

    // Explicit Consent Dialog before external AI upload
    aiConsentCapability?.let { cap ->
        LumiAiUploadConsentDialog(
            capability = cap,
            providerName = LumiAiEngine.activeProvider.providerDisplayName,
            prompt = aiPromptText.trim(),
            onDismiss = { aiConsentCapability = null },
            onConfirmUpload = {
                aiConsentCapability = null
                runRemoteAi(cap)
            },
        )
    }

    // Honest API Provider Configuration Boundary Dialog
    aiInfoCapability?.let { cap ->
        AlertDialog(
            onDismissRequest = { aiInfoCapability = null },
            title = { Text(cap.title) },
            text = {
                Text(
                    "${cap.statusNote ?: cap.subtitle} LUMA keeps your photos private on-device and never silently uploads them.",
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
            .padding(top = 4.dp, bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(EditorTool.entries, key = { it.name }) { tool ->
            val selected = tool == activeTool
            val tint by animateColorAsState(
                targetValue = when {
                    selected -> Color.White
                    tool.comingSoon -> Color(0xFF565A64)
                    else -> StudioMutedText
                },
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "tool-tint",
            )
            val interaction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .width(62.dp)
                    .minimumInteractiveComponentSize()
                    .pressScale(interactionSource = interaction, pressedScale = 0.92f)
                    .alpha(if (tool.comingSoon && !selected) 0.72f else 1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = { onSelectTool(tool) },
                    )
                    .padding(vertical = 6.dp)
                    .testTag("editor_tool_${tool.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    StudioToolIcon(
                        tool = tool,
                        tint = tint,
                        size = 22.dp,
                    )
                    if (tool.comingSoon) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF282B33))
                                .padding(horizontal = 3.dp),
                        ) {
                            Text(
                                text = "Soon",
                                color = Color(0xFFA8B0BF),
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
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
