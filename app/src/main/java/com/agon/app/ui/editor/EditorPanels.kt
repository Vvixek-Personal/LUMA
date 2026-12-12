package com.agon.app.ui.editor

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import kotlin.math.roundToInt

private val StudioMuted = Color(0xFF7D818B)
private val StudioTile = Color(0xFF1A1C21)

@Composable
fun FiltersToolPanel(
    selectedCategory: FilterCategory,
    selectedFilterId: String,
    filterIntensity: Float,
    presetThumbnails: Map<String, Bitmap>,
    onSelectCategory: (FilterCategory) -> Unit,
    onSelectFilter: (String) -> Unit,
    onIntensityLive: (Float) -> Unit,
    onIntensityCommit: () -> Unit,
) {
    val categoryPresets = remember(selectedCategory) {
        EditorPresets.presetsForCategory(selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
    ) {
        // Optional subtle intensity slider when a preset is active
        if (selectedFilterId != "none") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Strength",
                    color = StudioMuted,
                    fontSize = 11.sp,
                )
                StudioSlider(
                    value = filterIntensity,
                    valueRange = 0f..1f,
                    onValueChange = onIntensityLive,
                    onValueChangeFinished = onIntensityCommit,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(filterIntensity * 100f).roundToInt()}%",
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.width(34.dp),
                )
            }
        }

        // Category selector row matching reference: [∅]  Trends   Mood   Cities   Movies   Retro
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val noneSelected = selectedFilterId == "none"
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectFilter("none") }
                    .testTag("filter_none_button"),
                contentAlignment = Alignment.Center,
            ) {
                NoFilterSlashIcon(
                    tint = if (noneSelected) Color.White else StudioMuted,
                    size = 18.dp,
                )
            }
            FilterCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else StudioMuted,
                    animationSpec = MotionTokens.fastEffectsSpec(),
                    label = "cat-color",
                )
                Text(
                    text = category.label,
                    color = labelColor,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    modifier = Modifier
                        .clickable { onSelectCategory(category) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("filter_cat_${category.name.lowercase()}"),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Preset Thumbnail Carousel (rounded portrait/rectangular cards with actual graded image previews)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(categoryPresets, key = { it.id }) { preset ->
                val isSelected = preset.id == selectedFilterId
                val thumb = presetThumbnails[preset.id]
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .pressScale(interactionSource = interaction, pressedScale = 0.95f)
                        .size(width = 76.dp, height = 88.dp)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .border(1.5.dp, Color.White, RoundedCornerShape(14.dp))
                                    .padding(2.5.dp)
                            } else {
                                Modifier
                            },
                        )
                        .clip(RoundedCornerShape(if (isSelected) 11.dp else 13.dp))
                        .background(StudioTile)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelectFilter(preset.id) },
                        )
                        .testTag("preset_card_${preset.id}"),
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = preset.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                                ),
                            ),
                    )
                    Text(
                        text = preset.name,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

private enum class AdjustParam(
    val label: String,
    val range: ClosedFloatingPointRange<Float>,
) {
    Exposure("Exposure", -1f..1f),
    Brightness("Brightness", -1f..1f),
    Contrast("Contrast", -1f..1f),
    Saturation("Saturation", -1f..1f),
    Temperature("Temp", -1f..1f),
    Tint("Tint", -1f..1f),
    Highlights("Highlights", -1f..1f),
    Shadows("Shadows", -1f..1f),
    Whites("Whites", -1f..1f),
    Blacks("Blacks", -1f..1f),
    Sharpness("Sharpness", 0f..1f),
    Clarity("Clarity", 0f..1f),
    Vignette("Vignette", 0f..1f),
    Grain("Grain", 0f..1f),
}

@Composable
fun AdjustToolPanel(
    adjustments: ColorAdjustments,
    onLiveAdjust: (ColorAdjustments) -> Unit,
    onCommitAdjust: (ColorAdjustments) -> Unit,
) {
    var selectedParam by remember { mutableStateOf(AdjustParam.Exposure) }

    fun valueOf(param: AdjustParam): Float = when (param) {
        AdjustParam.Exposure -> adjustments.exposure
        AdjustParam.Brightness -> adjustments.brightness
        AdjustParam.Contrast -> adjustments.contrast
        AdjustParam.Saturation -> adjustments.saturation
        AdjustParam.Temperature -> adjustments.temperature
        AdjustParam.Tint -> adjustments.tint
        AdjustParam.Highlights -> adjustments.highlights
        AdjustParam.Shadows -> adjustments.shadows
        AdjustParam.Whites -> adjustments.whites
        AdjustParam.Blacks -> adjustments.blacks
        AdjustParam.Sharpness -> adjustments.sharpness
        AdjustParam.Clarity -> adjustments.clarity
        AdjustParam.Vignette -> adjustments.vignette
        AdjustParam.Grain -> adjustments.grain
    }

    fun withValue(param: AdjustParam, v: Float): ColorAdjustments = when (param) {
        AdjustParam.Exposure -> adjustments.copy(exposure = v)
        AdjustParam.Brightness -> adjustments.copy(brightness = v)
        AdjustParam.Contrast -> adjustments.copy(contrast = v)
        AdjustParam.Saturation -> adjustments.copy(saturation = v)
        AdjustParam.Temperature -> adjustments.copy(temperature = v)
        AdjustParam.Tint -> adjustments.copy(tint = v)
        AdjustParam.Highlights -> adjustments.copy(highlights = v)
        AdjustParam.Shadows -> adjustments.copy(shadows = v)
        AdjustParam.Whites -> adjustments.copy(whites = v)
        AdjustParam.Blacks -> adjustments.copy(blacks = v)
        AdjustParam.Sharpness -> adjustments.copy(sharpness = v)
        AdjustParam.Clarity -> adjustments.copy(clarity = v)
        AdjustParam.Vignette -> adjustments.copy(vignette = v)
        AdjustParam.Grain -> adjustments.copy(grain = v)
    }

    val currentVal = valueOf(selectedParam)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${selectedParam.label}  ${(currentVal * 100f).roundToInt()}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (kotlin.math.abs(currentVal) > 0.005f) {
                    Text(
                        text = "Reset",
                        color = Color(0xFFA8C7FA),
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clickable { onCommitAdjust(withValue(selectedParam, 0f)) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                if (!adjustments.isDefault()) {
                    Text(
                        text = "Reset all",
                        color = StudioMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clickable { onCommitAdjust(ColorAdjustments.DEFAULT) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
        }

        StudioSlider(
            value = currentVal,
            valueRange = selectedParam.range,
            onValueChange = { onLiveAdjust(withValue(selectedParam, it)) },
            onValueChangeFinished = { onCommitAdjust(adjustments) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AdjustParam.entries) { param ->
                val isSelected = param == selectedParam
                val isModified = kotlin.math.abs(valueOf(param)) > 0.01f
                StudioChip(
                    label = param.label,
                    selected = isSelected,
                    dotIndicator = isModified,
                    onClick = { selectedParam = param },
                )
            }
        }
    }
}

@Composable
fun RetouchToolPanel(
    activeRetouchTool: RetouchToolType,
    brushRadiusNorm: Float,
    skinSmoothIntensity: Float,
    detailSharpenIntensity: Float,
    strokeCount: Int,
    onSelectRetouchTool: (RetouchToolType) -> Unit,
    onBrushRadiusChange: (Float) -> Unit,
    onSmoothLive: (Float) -> Unit,
    onSmoothCommit: () -> Unit,
    onDetailLive: (Float) -> Unit,
    onDetailCommit: () -> Unit,
    onClearRetouch: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
    ) {
        when (activeRetouchTool) {
            RetouchToolType.SkinSmooth -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Skin smooth  ${(skinSmoothIntensity * 100f).roundToInt()}%",
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                    if (skinSmoothIntensity > 0.01f) {
                        Text(
                            text = "Reset",
                            color = Color(0xFFA8C7FA),
                            fontSize = 11.5.sp,
                            modifier = Modifier.clickable {
                                onSmoothLive(0f)
                                onSmoothCommit()
                            },
                        )
                    }
                }
                StudioSlider(
                    value = skinSmoothIntensity,
                    valueRange = 0f..1f,
                    onValueChange = onSmoothLive,
                    onValueChangeFinished = onSmoothCommit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                )
            }
            RetouchToolType.DetailBoost -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Detail & sharpen  ${(detailSharpenIntensity * 100f).roundToInt()}%",
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                    if (detailSharpenIntensity > 0.01f) {
                        Text(
                            text = "Reset",
                            color = Color(0xFFA8C7FA),
                            fontSize = 11.5.sp,
                            modifier = Modifier.clickable {
                                onDetailLive(0f)
                                onDetailCommit()
                            },
                        )
                    }
                }
                StudioSlider(
                    value = detailSharpenIntensity,
                    valueRange = 0f..1f,
                    onValueChange = onDetailLive,
                    onValueChangeFinished = onDetailCommit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                )
            }
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Paint on image (${activeRetouchTool.label}) · Size ${(brushRadiusNorm * 1000f).roundToInt()}",
                        color = Color.White,
                        fontSize = 11.5.sp,
                    )
                    if (strokeCount > 0) {
                        Text(
                            text = "Clear ($strokeCount)",
                            color = Color(0xFFA8C7FA),
                            fontSize = 11.5.sp,
                            modifier = Modifier.clickable(onClick = onClearRetouch),
                        )
                    }
                }
                StudioSlider(
                    value = brushRadiusNorm,
                    valueRange = 0.015f..0.12f,
                    onValueChange = onBrushRadiusChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(RetouchToolType.entries) { tool ->
                StudioChip(
                    label = tool.label,
                    selected = tool == activeRetouchTool,
                    onClick = { onSelectRetouchTool(tool) },
                )
            }
        }
    }
}

@Composable
fun LumiAiToolPanel(
    promptText: String,
    processingState: LumiAiProcessingState,
    providerConfigured: Boolean,
    providerName: String,
    isComparingAi: Boolean,
    onPromptChange: (String) -> Unit,
    onRunFeature: (LumiAiCapability) -> Unit,
    onCancelProcessing: () -> Unit,
    onCompareToggle: () -> Unit,
    onApplyResult: () -> Unit,
    onDiscardResult: () -> Unit,
    onRetryLast: () -> Unit,
    onJumpToManualRetouch: () -> Unit,
) {
    val isBusy = processingState is LumiAiProcessingState.Waiting ||
        processingState is LumiAiProcessingState.PreparingImage ||
        processingState is LumiAiProcessingState.Uploading ||
        processingState is LumiAiProcessingState.Processing ||
        processingState is LumiAiProcessingState.DownloadingResult

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Provider honesty banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    text = if (providerConfigured) providerName else "Local analysis ready · Cloud API unconfigured",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isBusy) {
                Text(
                    text = "Cancel",
                    color = Color(0xFFFF7A7A),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(onClick = onCancelProcessing)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Honest processing progress / result / error status bar
        when (val st = processingState) {
            LumiAiProcessingState.Idle -> Unit
            is LumiAiProcessingState.Waiting -> AiStatusBar("Waiting…", indeterminate = true)
            is LumiAiProcessingState.PreparingImage -> AiStatusBar("Preparing image…", indeterminate = true)
            is LumiAiProcessingState.Uploading -> AiStatusBar("Uploading to provider…", progress = st.progress, indeterminate = st.progress == null)
            is LumiAiProcessingState.Processing -> AiStatusBar(st.detail, indeterminate = true)
            is LumiAiProcessingState.DownloadingResult -> AiStatusBar("Downloading result…", indeterminate = true)
            is LumiAiProcessingState.Cancelled -> {
                Text(
                    text = "Cancelled.",
                    color = StudioMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
            is LumiAiProcessingState.Failed -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF28191C))
                        .border(0.7.dp, Color(0x55FF7A7A), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = st.message,
                        color = Color(0xFFFFB4B4),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!st.isConfigurationIssue) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Retry",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onRetryLast),
                        )
                    }
                }
            }
            is LumiAiProcessingState.Completed -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A222B))
                        .border(0.7.dp, Color(0x44A8C7FA), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = st.summary,
                        color = Color(0xFFA8C7FA),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (st.savedResultPath != null || st.adjustmentReport != null) {
                        Text(
                            text = if (isComparingAi) "Result" else "Compare",
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable(onClick = onCompareToggle),
                        )
                        Text(
                            text = "Discard",
                            color = Color(0xFFFF8F8F),
                            fontSize = 11.sp,
                            modifier = Modifier.clickable(onClick = onDiscardResult),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.White)
                                .clickable(onClick = onApplyResult)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text("Apply", color = Color(0xFF101114), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Natural-language prompt input for prompt-guided remote actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioTile)
                .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = promptText,
                onValueChange = onPromptChange,
                singleLine = true,
                cursorBrush = SolidColor(Color.White),
                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("lumiai_prompt_input"),
                decorationBox = { inner ->
                    if (promptText.isEmpty()) {
                        Text(
                            text = "Describe an AI edit (used with configured API provider)…",
                            color = StudioMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )
        }

        // Capability cards (honest Local vs API badges)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LumiAiEngine.capabilities, key = { it.id }) { cap ->
                val isLocal = cap.isLocalOnDevice
                val canRun = isLocal || providerConfigured
                val bg = if (canRun) Color(0xFF1E222B) else Color(0xFF15171C)
                val border = if (isLocal) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f)
                Column(
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(0.75.dp, border, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBusy) {
                            onRunFeature(cap)
                        }
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                        .testTag("lumiai_cap_${cap.id.name.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(
                            imageVector = if (isLocal) Icons.Outlined.AutoAwesome else Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = if (canRun) Color.White else StudioMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isLocal) Color(0x2867D49A) else Color(0x22A8C7FA),
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = if (isLocal) "Local" else "API",
                                color = if (isLocal) Color(0xFF8BE8B5) else Color(0xFFA8C7FA),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = cap.title,
                        color = if (canRun) Color.White else Color(0xFFC5CAD4),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cap.subtitle,
                        color = StudioMuted,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cap.id == LumiAiFeatureId.ObjectRemoval && !providerConfigured) {
                        Text(
                            text = "Use Retouch brush →",
                            color = Color(0xFFA8C7FA),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(onClick = onJumpToManualRetouch),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStatusBar(
    label: String,
    progress: Float? = null,
    indeterminate: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, color = Color(0xFFA8C7FA), fontSize = 11.sp)
        if (indeterminate || progress == null) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                color = Color.White,
                trackColor = Color(0xFF2B2E36),
            )
        } else {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                color = Color.White,
                trackColor = Color(0xFF2B2E36),
            )
        }
    }
}

@Composable
fun LumiAiUploadConsentDialog(
    capability: LumiAiCapability,
    providerName: String,
    prompt: String,
    onDismiss: () -> Unit,
    onConfirmUpload: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload photo for ${capability.title}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "LUMA will send a resized JPEG copy of this photo to your configured AI provider ($providerName).",
                    fontSize = 13.sp,
                )
                if (prompt.isNotBlank()) {
                    Text(
                        text = "Prompt: \"$prompt\"",
                        fontSize = 12.sp,
                        color = StudioMuted,
                    )
                }
                Text(
                    text = "Your original photo stays untouched on-device. No upload happens without your confirmation.",
                    fontSize = 11.5.sp,
                    color = StudioMuted,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmUpload,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF101114)),
            ) {
                Text("Upload & run")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun StudioSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier.height(32.dp),
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color(0xFF2B2E36),
        ),
    )
}

@Composable
fun StudioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    dotIndicator: Boolean = false,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color.White else StudioTile,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "chip-bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color(0xFF101114) else Color(0xFFD5D8DF),
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "chip-fg",
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dotIndicator) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFF101114) else Color(0xFFA8C7FA)),
            )
        }
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
