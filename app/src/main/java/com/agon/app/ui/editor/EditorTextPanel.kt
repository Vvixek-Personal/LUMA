package com.agon.app.ui.editor

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.MotionTokens
import kotlin.math.roundToInt

private val TextDockSurface = Color(0xFF14161B)
private val TextDockTile = Color(0xFF1C1F26)
private val TextDockMuted = Color(0xFF8B909C)
private val TextDockBorder = Color(0x26FFFFFF)

enum class TextPanelSection(val label: String) {
    Text("Text"),
    Font("Font"),
    Style("Style"),
    Type("Type"),
    Effects("Effects"),
    Position("Position"),
}

enum class LayerReorderAction {
    ToFront,
    Forward,
    Backward,
    ToBack,
}

@Composable
fun TextToolPanel(
    selectedText: TextLayer?,
    onCreateTemplate: (TextTemplateKind) -> Unit,
    onEditTextClick: (TextLayer) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onReorderSelected: (LayerReorderAction) -> Unit,
    onUpdateSelectedLive: (TextLayer) -> Unit,
    onUpdateSelectedCommit: (TextLayer) -> Unit,
) {
    var activeSection by remember { mutableStateOf(TextPanelSection.Font) }
    var fontQuery by remember { mutableStateOf("") }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        if (selectedText == null) {
            TextTemplatesEmptyBar(onCreateTemplate = onCreateTemplate)
            return@Column
        }

        // Scrollable section tabs (Edit / Font / Style / Type / Effects / Position)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextPanelSection.entries.forEach { sec ->
                val selected = activeSection == sec
                val bg by animateColorAsState(
                    targetValue = if (selected) Color.White else TextDockTile,
                    animationSpec = MotionTokens.fastEffectsSpec(),
                    label = "text-tab-bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) Color(0xFF101114) else Color(0xFFD5D8DF),
                    animationSpec = MotionTokens.fastEffectsSpec(),
                    label = "text-tab-fg",
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { activeSection = sec }
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                        .testTag("text_tab_${sec.name.lowercase()}"),
                ) {
                    Text(
                        text = sec.label,
                        color = fg,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }

        // Scrollable contextual panel body (bounded height so photo stays prominent)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 112.dp, max = 216.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (activeSection) {
                TextPanelSection.Text -> TextActionsSection(
                    selectedText = selectedText,
                    onEdit = { onEditTextClick(selectedText) },
                    onDuplicate = onDuplicateSelected,
                    onDelete = onDeleteSelected,
                    onCreateTemplate = onCreateTemplate,
                )

                TextPanelSection.Font -> FontPickerSection(
                    layer = selectedText,
                    query = fontQuery,
                    onQueryChange = { fontQuery = it },
                    onCommit = onUpdateSelectedCommit,
                )

                TextPanelSection.Style -> StyleColorSection(
                    layer = selectedText,
                    showCustomPicker = showCustomColorPicker,
                    onToggleCustomPicker = { showCustomColorPicker = !showCustomColorPicker },
                    onLive = onUpdateSelectedLive,
                    onCommit = onUpdateSelectedCommit,
                )

                TextPanelSection.Type -> TypographySection(
                    layer = selectedText,
                    onLive = onUpdateSelectedLive,
                    onCommit = onUpdateSelectedCommit,
                )

                TextPanelSection.Effects -> EffectsSection(
                    layer = selectedText,
                    onLive = onUpdateSelectedLive,
                    onCommit = onUpdateSelectedCommit,
                )

                TextPanelSection.Position -> PositionSection(
                    layer = selectedText,
                    onLive = onUpdateSelectedLive,
                    onCommit = onUpdateSelectedCommit,
                    onReorder = onReorderSelected,
                )
            }
        }
    }
}

@Composable
private fun TextTemplatesEmptyBar(
    onCreateTemplate: (TextTemplateKind) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Tap a style to add text · Double-tap text on photo to edit",
            color = TextDockMuted,
            fontSize = 11.5.sp,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(TextTemplateKind.entries) { kind ->
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (kind == TextTemplateKind.AddText) Color.White else TextDockTile)
                        .border(0.75.dp, TextDockBorder, RoundedCornerShape(14.dp))
                        .clickable { onCreateTemplate(kind) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("text_template_${kind.name.lowercase()}"),
                ) {
                    val fg = if (kind == TextTemplateKind.AddText) Color(0xFF101114) else Color.White
                    val fontOpt = when (kind) {
                        TextTemplateKind.AddText -> TextFontOption.PlusJakartaSans
                        TextTemplateKind.Heading -> TextFontOption.Montserrat
                        TextTemplateKind.Subtitle -> TextFontOption.PlayfairDisplay
                        TextTemplateKind.Body -> TextFontOption.Inter
                    }
                    Text(
                        text = kind.label,
                        color = fg,
                        fontFamily = EditorFonts.composeFontFamily(fontOpt),
                        fontSize = when (kind) {
                            TextTemplateKind.Heading -> 15.sp
                            TextTemplateKind.Subtitle -> 13.5.sp
                            else -> 13.sp
                        },
                        fontWeight = if (kind == TextTemplateKind.Body) FontWeight.Normal else FontWeight.Bold,
                        fontStyle = if (kind == TextTemplateKind.Subtitle) FontStyle.Italic else FontStyle.Normal,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = kind.sample,
                        color = if (kind == TextTemplateKind.AddText) Color(0xFF4A4D56) else TextDockMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TextActionsSection(
    selectedText: TextLayer,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onCreateTemplate: (TextTemplateKind) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DockMiniButton(
            icon = Icons.Outlined.Edit,
            label = "Edit",
            highlighted = true,
            onClick = onEdit,
            modifier = Modifier.weight(1f),
        )
        DockMiniButton(
            icon = Icons.Outlined.ContentCopy,
            label = "Duplicate",
            onClick = onDuplicate,
            modifier = Modifier.weight(1f),
        )
        DockMiniButton(
            icon = Icons.Outlined.DeleteOutline,
            label = "Delete",
            tint = Color(0xFFFF7A7A),
            onClick = onDelete,
            modifier = Modifier.weight(1f),
        )
    }

    Text(
        text = "Add another layer",
        color = TextDockMuted,
        fontSize = 11.sp,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextTemplateKind.entries.forEach { kind ->
            DockChip(
                label = "+ ${kind.label}",
                selected = false,
                onClick = { onCreateTemplate(kind) },
            )
        }
    }

    Text(
        text = "\"${selectedText.text}\"",
        color = TextDockMuted,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FontPickerSection(
    layer: TextLayer,
    query: String,
    onQueryChange: (String) -> Unit,
    onCommit: (TextLayer) -> Unit,
) {
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) TextFontOption.entries
        else TextFontOption.entries.filter {
            it.label.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    // Compact dark search input
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TextDockTile)
            .border(0.6.dp, TextDockBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = "Search fonts", tint = TextDockMuted, modifier = Modifier.size(16.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            cursorBrush = SolidColor(Color.White),
            textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Search fonts (Sans, Serif, Display, Script…)", color = TextDockMuted, fontSize = 12.sp)
                inner()
            },
        )
    }

    // Visual font preview cards using the actual bundled TTFs
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filtered, key = { it.name }) { fontOpt ->
            val selected = layer.font == fontOpt
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color.White else TextDockTile)
                    .border(0.75.dp, if (selected) Color.White else TextDockBorder, RoundedCornerShape(12.dp))
                    .clickable { onCommit(layer.copy(font = fontOpt)) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("font_card_${fontOpt.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Ag",
                    color = if (selected) Color(0xFF101114) else Color.White,
                    fontFamily = EditorFonts.composeFontFamily(fontOpt),
                    fontSize = 20.sp,
                    maxLines = 1,
                )
                Text(
                    text = fontOpt.label,
                    color = if (selected) Color(0xFF33363F) else TextDockMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    // Weight + Italic + Underline strip
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextWeightOption.entries.forEach { w ->
            DockChip(
                label = w.label,
                selected = layer.weight == w,
                onClick = { onCommit(layer.copy(weight = w)) },
            )
        }
        IconTogglePill(
            icon = Icons.Outlined.FormatItalic,
            contentDescription = "Italic",
            selected = layer.italic,
            onClick = { onCommit(layer.copy(italic = !layer.italic)) },
        )
        IconTogglePill(
            icon = Icons.Outlined.FormatUnderlined,
            contentDescription = "Underline",
            selected = layer.underline,
            onClick = { onCommit(layer.copy(underline = !layer.underline)) },
        )
    }
}

@Composable
private fun StyleColorSection(
    layer: TextLayer,
    showCustomPicker: Boolean,
    onToggleCustomPicker: () -> Unit,
    onLive: (TextLayer) -> Unit,
    onCommit: (TextLayer) -> Unit,
) {
    Text("Text color", color = TextDockMuted, fontSize = 11.sp)
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
                        ),
                    )
                    .border(if (showCustomPicker) 2.dp else 1.dp, Color.White, CircleShape)
                    .clickable(onClick = onToggleCustomPicker),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Palette, contentDescription = "Custom color", tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
        items(EditorFonts.paletteColors) { argb ->
            SwatchDot(
                color = Color(argb),
                selected = layer.colorArgb == argb,
                onClick = { onCommit(layer.copy(colorArgb = argb)) },
            )
        }
    }

    if (showCustomPicker) {
        CustomHsvColorSliders(
            initialArgb = layer.colorArgb,
            onColorLive = { onLive(layer.copy(colorArgb = it)) },
            onColorCommit = { onCommit(layer.copy(colorArgb = it)) },
        )
    }

    LabeledSliderRow(
        label = "Opacity",
        valueText = "${(layer.opacity * 100f).roundToInt()}%",
        value = layer.opacity,
        range = 0.1f..1f,
        onLive = { onLive(layer.copy(opacity = it)) },
        onCommit = { onCommit(layer) },
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Bg:", color = TextDockMuted, fontSize = 11.sp)
        TextBgStyle.entries.forEach { bgStyle ->
            DockChip(
                label = bgStyle.label,
                selected = layer.bgStyle == bgStyle,
                onClick = {
                    val nextEffect = if (bgStyle != TextBgStyle.None && layer.effect == TextEffectType.Background) {
                        TextEffectType.Background
                    } else {
                        layer.effect
                    }
                    onCommit(layer.copy(bgStyle = bgStyle, effect = nextEffect))
                },
            )
        }
    }

    if (layer.bgStyle != TextBgStyle.None || layer.effect == TextEffectType.Background) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EditorFonts.paletteColors) { argb ->
                SwatchDot(
                    color = Color(argb),
                    selected = layer.bgColorArgb == argb,
                    onClick = { onCommit(layer.copy(bgColorArgb = argb)) },
                )
            }
        }
        LabeledSliderRow(
            label = "Bg Opacity",
            valueText = "${(layer.bgOpacity * 100f).roundToInt()}%",
            value = layer.bgOpacity,
            range = 0.05f..1f,
            onLive = { onLive(layer.copy(bgOpacity = it)) },
            onCommit = { onCommit(layer) },
        )
        LabeledSliderRow(
            label = "Padding",
            valueText = "${(layer.bgPadding * 100f).roundToInt()}",
            value = layer.bgPadding,
            range = 0f..1f,
            onLive = { onLive(layer.copy(bgPadding = it)) },
            onCommit = { onCommit(layer) },
        )
        if (layer.bgStyle != TextBgStyle.Pill) {
            LabeledSliderRow(
                label = "Roundness",
                valueText = "${(layer.bgCornerRadius * 100f).roundToInt()}",
                value = layer.bgCornerRadius,
                range = 0f..1f,
                onLive = { onLive(layer.copy(bgCornerRadius = it)) },
                onCommit = { onCommit(layer) },
            )
        }
    }
}

@Composable
private fun TypographySection(
    layer: TextLayer,
    onLive: (TextLayer) -> Unit,
    onCommit: (TextLayer) -> Unit,
) {
    // Canva-inspired Size Stepper (- [32] +) alongside B / I / U
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(TextDockTile)
                .border(0.7.dp, TextDockBorder, RoundedCornerShape(10.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clickable {
                        onCommit(layer.copy(fontSizeSp = (layer.fontSizeSp - 2f).coerceIn(12f, 84f)))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease size", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "${layer.fontSizeSp.roundToInt()}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clickable {
                        onCommit(layer.copy(fontSizeSp = (layer.fontSizeSp + 2f).coerceIn(12f, 84f)))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase size", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTogglePill(
                icon = Icons.Outlined.FormatBold,
                contentDescription = "Bold",
                selected = layer.bold,
                onClick = {
                    val nextW = if (layer.bold) TextWeightOption.Regular else TextWeightOption.Bold
                    onCommit(layer.copy(weight = nextW))
                },
            )
            IconTogglePill(
                icon = Icons.Outlined.FormatItalic,
                contentDescription = "Italic",
                selected = layer.italic,
                onClick = { onCommit(layer.copy(italic = !layer.italic)) },
            )
            IconTogglePill(
                icon = Icons.Outlined.FormatUnderlined,
                contentDescription = "Underline",
                selected = layer.underline,
                onClick = { onCommit(layer.copy(underline = !layer.underline)) },
            )
        }
    }

    // Align + Case transform row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            IconTogglePill(
                icon = Icons.AutoMirrored.Outlined.FormatAlignLeft,
                contentDescription = "Align left",
                selected = layer.align == TextAlignOption.Left,
                onClick = { onCommit(layer.copy(align = TextAlignOption.Left)) },
            )
            IconTogglePill(
                icon = Icons.Outlined.FormatAlignCenter,
                contentDescription = "Align center",
                selected = layer.align == TextAlignOption.Center,
                onClick = { onCommit(layer.copy(align = TextAlignOption.Center)) },
            )
            IconTogglePill(
                icon = Icons.AutoMirrored.Outlined.FormatAlignRight,
                contentDescription = "Align right",
                selected = layer.align == TextAlignOption.Right,
                onClick = { onCommit(layer.copy(align = TextAlignOption.Right)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            TextTransformOption.entries.forEach { t ->
                DockChip(
                    label = t.shortLabel,
                    selected = layer.textTransform == t,
                    onClick = { onCommit(layer.copy(textTransform = t)) },
                )
            }
        }
    }

    LabeledSliderRow(
        label = "Letter space",
        valueText = "${(layer.letterSpacingEm * 100f).roundToInt()}",
        value = layer.letterSpacingEm,
        range = -0.06f..0.35f,
        onLive = { onLive(layer.copy(letterSpacingEm = it)) },
        onCommit = { onCommit(layer) },
    )
    LabeledSliderRow(
        label = "Line height",
        valueText = String.format("%.2f", layer.lineHeightMultiplier),
        value = layer.lineHeightMultiplier,
        range = 0.85f..2.1f,
        onLive = { onLive(layer.copy(lineHeightMultiplier = it)) },
        onCommit = { onCommit(layer) },
    )
}

@Composable
private fun EffectsSection(
    layer: TextLayer,
    onLive: (TextLayer) -> Unit,
    onCommit: (TextLayer) -> Unit,
) {
    // Visual "Ag" effect cards inspired by reference
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        items(TextEffectType.entries, key = { it.name }) { effect ->
            val selected = layer.effect == effect
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable {
                        val updated = when (effect) {
                            TextEffectType.Neon -> if (layer.effectColorArgb == 0xFF000000.toInt()) {
                                layer.copy(effect = effect, effectColorArgb = 0xFFFF3CAC.toInt())
                            } else {
                                layer.copy(effect = effect)
                            }
                            TextEffectType.Background -> layer.copy(
                                effect = effect,
                                bgStyle = if (layer.bgStyle == TextBgStyle.None) TextBgStyle.TranslucentBox else layer.bgStyle,
                            )
                            else -> layer.copy(effect = effect)
                        }
                        onCommit(updated)
                    }
                    .testTag("text_effect_${effect.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 68.dp, height = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TextDockTile)
                        .border(
                            width = if (selected) 1.8.dp else 0.75.dp,
                            color = if (selected) Color.White else TextDockBorder,
                            shape = RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    EffectTileGlyph(effect = effect)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = effect.label,
                    color = if (selected) Color.White else TextDockMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        }
    }

    // Contextual sliders tailored to the selected effect
    when (layer.effect) {
        TextEffectType.None -> Unit
        TextEffectType.Background -> {
            LabeledSliderRow(
                label = "Roundness",
                valueText = "${(layer.bgCornerRadius * 100f).roundToInt()}",
                value = layer.bgCornerRadius,
                range = 0f..1f,
                onLive = { onLive(layer.copy(bgCornerRadius = it)) },
                onCommit = { onCommit(layer) },
            )
            LabeledSliderRow(
                label = "Spread",
                valueText = "${(layer.bgPadding * 100f).roundToInt()}",
                value = layer.bgPadding,
                range = 0f..1f,
                onLive = { onLive(layer.copy(bgPadding = it)) },
                onCommit = { onCommit(layer) },
            )
            LabeledSliderRow(
                label = "Opacity",
                valueText = "${(layer.bgOpacity * 100f).roundToInt()}%",
                value = layer.bgOpacity,
                range = 0.05f..1f,
                onLive = { onLive(layer.copy(bgOpacity = it)) },
                onCommit = { onCommit(layer) },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EditorFonts.paletteColors) { argb ->
                    SwatchDot(
                        color = Color(argb),
                        selected = layer.bgColorArgb == argb,
                        onClick = { onCommit(layer.copy(bgColorArgb = argb)) },
                    )
                }
            }
        }
        TextEffectType.Shadow, TextEffectType.Lift -> {
            LabeledSliderRow(
                label = "Intensity",
                valueText = "${(layer.effectIntensity * 100f).roundToInt()}",
                value = layer.effectIntensity,
                range = 0.1f..1f,
                onLive = { onLive(layer.copy(effectIntensity = it)) },
                onCommit = { onCommit(layer) },
            )
            LabeledSliderRow(
                label = "Blur",
                valueText = "${(layer.shadowBlur * 100f).roundToInt()}",
                value = layer.shadowBlur,
                range = 0f..1f,
                onLive = { onLive(layer.copy(shadowBlur = it)) },
                onCommit = { onCommit(layer) },
            )
            if (layer.effect == TextEffectType.Shadow) {
                LabeledSliderRow(
                    label = "Offset Y",
                    valueText = "${(layer.shadowOffsetY * 100f).roundToInt()}",
                    value = layer.shadowOffsetY,
                    range = -1f..1f,
                    onLive = { onLive(layer.copy(shadowOffsetY = it)) },
                    onCommit = { onCommit(layer) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EditorFonts.paletteColors) { argb ->
                        SwatchDot(
                            color = Color(argb),
                            selected = layer.effectColorArgb == argb,
                            onClick = { onCommit(layer.copy(effectColorArgb = argb)) },
                        )
                    }
                }
            }
        }
        TextEffectType.Hollow, TextEffectType.Splice -> {
            LabeledSliderRow(
                label = "Thickness",
                valueText = "${(layer.outlineThickness * 100f).roundToInt()}",
                value = layer.outlineThickness,
                range = 0.1f..1f,
                onLive = { onLive(layer.copy(outlineThickness = it)) },
                onCommit = { onCommit(layer) },
            )
            if (layer.effect == TextEffectType.Splice) {
                LabeledSliderRow(
                    label = "Offset",
                    valueText = "${(layer.effectIntensity * 100f).roundToInt()}",
                    value = layer.effectIntensity,
                    range = 0.1f..1f,
                    onLive = { onLive(layer.copy(effectIntensity = it)) },
                    onCommit = { onCommit(layer) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EditorFonts.paletteColors) { argb ->
                        SwatchDot(
                            color = Color(argb),
                            selected = layer.effectColorArgb == argb,
                            onClick = { onCommit(layer.copy(effectColorArgb = argb)) },
                        )
                    }
                }
            }
        }
        TextEffectType.Echo, TextEffectType.Glitch -> {
            LabeledSliderRow(
                label = "Offset",
                valueText = "${(layer.effectIntensity * 100f).roundToInt()}",
                value = layer.effectIntensity,
                range = 0.1f..1f,
                onLive = { onLive(layer.copy(effectIntensity = it)) },
                onCommit = { onCommit(layer) },
            )
        }
        TextEffectType.Neon -> {
            LabeledSliderRow(
                label = "Glow",
                valueText = "${(layer.shadowBlur * 100f).roundToInt()}",
                value = layer.shadowBlur,
                range = 0.1f..1f,
                onLive = { onLive(layer.copy(shadowBlur = it)) },
                onCommit = { onCommit(layer) },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EditorFonts.paletteColors) { argb ->
                    SwatchDot(
                        color = Color(argb),
                        selected = layer.effectColorArgb == argb,
                        onClick = { onCommit(layer.copy(effectColorArgb = argb)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectTileGlyph(effect: TextEffectType) {
    val style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Box(contentAlignment = Alignment.Center) {
        when (effect) {
            TextEffectType.None -> Text("Ag", color = Color.White, style = style)
            TextEffectType.Shadow -> Text(
                "Ag",
                color = Color.White,
                style = style.copy(shadow = Shadow(Color.Black, Offset(3f, 4f), 2f)),
            )
            TextEffectType.Lift -> Text(
                "Ag",
                color = Color.White,
                style = style.copy(shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 3f), 12f)),
            )
            TextEffectType.Hollow -> Text(
                "Ag",
                color = Color.White,
                style = style.copy(drawStyle = Stroke(width = 2.6f, join = StrokeJoin.Round, cap = StrokeCap.Round)),
            )
            TextEffectType.Splice -> {
                Text("Ag", color = Color(0xFF9AA0AE), style = style, modifier = Modifier.graphicsLayer { translationX = 3f; translationY = 3f })
                Text("Ag", color = Color.White, style = style.copy(drawStyle = Stroke(width = 2.4f, join = StrokeJoin.Round)))
            }
            TextEffectType.Echo -> {
                Text("Ag", color = Color.White.copy(alpha = 0.25f), style = style, modifier = Modifier.graphicsLayer { translationX = 5f; translationY = 4f })
                Text("Ag", color = Color.White.copy(alpha = 0.55f), style = style, modifier = Modifier.graphicsLayer { translationX = 2.5f; translationY = 2f })
                Text("Ag", color = Color.White, style = style)
            }
            TextEffectType.Glitch -> {
                Text("Ag", color = Color(0xFF00F0FF), style = style, modifier = Modifier.graphicsLayer { translationX = -2.8f })
                Text("Ag", color = Color(0xFFFF00A8), style = style, modifier = Modifier.graphicsLayer { translationX = 2.8f })
                Text("Ag", color = Color.White, style = style)
            }
            TextEffectType.Neon -> Text(
                "Ag",
                color = Color.White,
                style = style.copy(shadow = Shadow(Color(0xFFFF3CAC), Offset.Zero, 14f)),
            )
            TextEffectType.Background -> Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text("Ag", color = Color.White, style = style)
            }
        }
    }
}

@Composable
private fun PositionSection(
    layer: TextLayer,
    onLive: (TextLayer) -> Unit,
    onCommit: (TextLayer) -> Unit,
    onReorder: (LayerReorderAction) -> Unit,
) {
    LabeledSliderRow(
        label = "Horizontal",
        valueText = "${(layer.normX * 100f).roundToInt()}%",
        value = layer.normX,
        range = 0.05f..0.95f,
        onLive = { onLive(layer.copy(normX = it)) },
        onCommit = { onCommit(layer) },
    )
    LabeledSliderRow(
        label = "Vertical",
        valueText = "${(layer.normY * 100f).roundToInt()}%",
        value = layer.normY,
        range = 0.05f..0.95f,
        onLive = { onLive(layer.copy(normY = it)) },
        onCommit = { onCommit(layer) },
    )
    LabeledSliderRow(
        label = "Rotation",
        valueText = "${layer.rotationDeg.roundToInt()}°",
        value = layer.rotationDeg,
        range = -180f..180f,
        onLive = { onLive(layer.copy(rotationDeg = it)) },
        onCommit = { onCommit(layer) },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DockChip(label = "Center H", selected = false, onClick = { onCommit(layer.copy(normX = 0.5f)) })
        DockChip(label = "Center V", selected = false, onClick = { onCommit(layer.copy(normY = 0.5f)) })
        DockChip(label = "0°", selected = false, onClick = { onCommit(layer.copy(rotationDeg = 0f)) })
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DockMiniButton(Icons.Outlined.FlipToFront, "Front", onClick = { onReorder(LayerReorderAction.ToFront) })
        DockMiniButton(Icons.Outlined.KeyboardArrowUp, "Forward", onClick = { onReorder(LayerReorderAction.Forward) })
        DockMiniButton(Icons.Outlined.KeyboardArrowDown, "Backward", onClick = { onReorder(LayerReorderAction.Backward) })
        DockMiniButton(Icons.Outlined.FlipToBack, "Back", onClick = { onReorder(LayerReorderAction.ToBack) })
    }
}

@Composable
private fun CustomHsvColorSliders(
    initialArgb: Int,
    onColorLive: (Int) -> Unit,
    onColorCommit: (Int) -> Unit,
) {
    val hsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var bri by remember { mutableFloatStateOf(hsv[2]) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TextDockSurface)
            .border(0.6.dp, TextDockBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        LabeledSliderRow(
            label = "Hue",
            valueText = "${hue.roundToInt()}°",
            value = hue,
            range = 0f..360f,
            onLive = {
                hue = it
                onColorLive(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri)))
            },
            onCommit = { onColorCommit(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri))) },
        )
        LabeledSliderRow(
            label = "Saturation",
            valueText = "${(sat * 100f).roundToInt()}%",
            value = sat,
            range = 0f..1f,
            onLive = {
                sat = it
                onColorLive(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri)))
            },
            onCommit = { onColorCommit(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri))) },
        )
        LabeledSliderRow(
            label = "Brightness",
            valueText = "${(bri * 100f).roundToInt()}%",
            value = bri,
            range = 0f..1f,
            onLive = {
                bri = it
                onColorLive(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri)))
            },
            onCommit = { onColorCommit(AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri))) },
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onLive: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, color = TextDockMuted, fontSize = 11.sp, modifier = Modifier.width(68.dp), maxLines = 1)
        StudioSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onLive,
            onValueChangeFinished = onCommit,
            modifier = Modifier.weight(1f),
        )
        Text(valueText, color = Color.White, fontSize = 10.5.sp, modifier = Modifier.width(38.dp), maxLines = 1)
    }
}

@Composable
private fun DockChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White else TextDockTile)
            .border(0.6.dp, if (selected) Color.White else TextDockBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF101114) else Color(0xFFE0E3EA),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun IconTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White else TextDockTile)
            .border(0.6.dp, if (selected) Color.White else TextDockBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color(0xFF101114) else Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun DockMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean = false,
    tint: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) Color.White else TextDockTile)
            .border(0.6.dp, TextDockBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) Color(0xFF101114) else tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (highlighted) Color(0xFF101114) else tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun SwatchDot(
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
