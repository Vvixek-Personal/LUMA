package com.agon.app.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.DateZoom
import com.agon.app.data.GridSize
import com.agon.app.data.SortOrder
import com.agon.app.data.ThemeMode
import com.agon.app.data.formatBytes
import com.agon.app.ui.components.ExpressiveButton
import com.agon.app.ui.components.FourQuadrantColorSwatch
import com.agon.app.ui.components.LiquidGlassSurface
import com.agon.app.ui.components.LumaWordmark
import com.agon.app.ui.components.rememberLumaHaptics
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import com.agon.app.ui.theme.ShapeFull
import com.agon.app.ui.theme.ShapeLarge
import com.agon.app.ui.theme.SpacingTokens
import com.agon.app.ui.theme.ThemePalettes
import com.agon.app.ui.theme.getSegmentShape
import com.agon.app.viewmodel.GalleryViewModel

@Composable
fun SettingsScreen(viewModel: GalleryViewModel) {
    val pinch by viewModel.pinchDateZoom.collectAsStateWithLifecycle()
    val aspect by viewModel.keepAspectRatio.collectAsStateWithLifecycle()
    val dateZoom by viewModel.dateZoom.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val colorPreset by viewModel.colorPreset.collectAsStateWithLifecycle()
    val amoledBlack by viewModel.amoledBlack.collectAsStateWithLifecycle()
    val standardMotion by viewModel.standardMotion.collectAsStateWithLifecycle()
    val hapticsOn by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val hiddenPin by viewModel.hiddenPin.collectAsStateWithLifecycle()
    val showDates by viewModel.showDates.collectAsStateWithLifecycle()
    val autoLock by viewModel.autoLockHidden.collectAsStateWithLifecycle()
    val autoplay by viewModel.autoplayVideos.collectAsStateWithLifecycle()
    val confirmDel by viewModel.confirmDelete.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val gridSize by viewModel.gridSize.collectAsStateWithLifecycle()
    val showName by viewModel.showViewerName.collectAsStateWithLifecycle()
    val muteDefault by viewModel.muteByDefault.collectAsStateWithLifecycle()
    val loopVideos by viewModel.loopVideos.collectAsStateWithLifecycle()
    val haptics = rememberLumaHaptics()
    var pinInput by remember { mutableStateOf("") }
    val stats = remember { viewModel.libraryStats() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 128.dp),
        ) {
            LumaWordmark(
                subtitle = "Settings",
                modifier = Modifier.padding(
                    start = SpacingTokens.L,
                    end = SpacingTokens.L,
                    top = SpacingTokens.M,
                    bottom = SpacingTokens.S,
                ),
            )

            SectionHeader("Look & feel")

            LiquidGlassSurface(
                shape = ShapeLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS),
            ) {
                Column(modifier = Modifier.padding(SpacingTokens.L)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(SpacingTokens.S))
                    SegmentedSelector(
                        options = ThemeMode.entries,
                        selected = themeMode,
                        labelOf = { it.name },
                        tagPrefix = "theme_mode",
                        onSelect = {
                            haptics.tick()
                            viewModel.setThemeMode(it)
                        },
                    )

                    Spacer(Modifier.height(SpacingTokens.L))

                    val selectedPaletteName = if (colorPreset == "dynamic") {
                        "Dynamic"
                    } else {
                        ThemePalettes.getById(colorPreset).name
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Color palette",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = selectedPaletteName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(SpacingTokens.S))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            item(key = "dynamic") {
                                DynamicPalettePill(
                                    selected = colorPreset == "dynamic",
                                    onClick = {
                                        haptics.tick()
                                        viewModel.setColorPreset("dynamic")
                                    },
                                )
                            }
                        }
                        items(ThemePalettes.all, key = { it.id }) { palette ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(56.dp),
                            ) {
                                FourQuadrantColorSwatch(
                                    palette = palette,
                                    selected = colorPreset == palette.id,
                                    onClick = {
                                        haptics.tick()
                                        viewModel.setColorPreset(palette.id)
                                    },
                                    modifier = Modifier.testTag("palette_${palette.id}"),
                                )
                                Text(
                                    text = palette.name.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (colorPreset == palette.id) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(SpacingTokens.L))

                    Text(
                        text = "Motion style",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(SpacingTokens.XS))
                    Text(
                        text = if (standardMotion) {
                            "Standard reduces spring overshoot for calmer transitions."
                        } else {
                            "Expressive uses lively springs and fluid glass motion."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(SpacingTokens.S))
                    SegmentedSelector(
                        options = listOf(false, true),
                        selected = standardMotion,
                        labelOf = { if (it) "Standard" else "Expressive" },
                        tagPrefix = "motion_style",
                        onSelect = {
                            haptics.tick()
                            viewModel.setStandardMotion(it)
                        },
                    )
                }
            }

            SettingsSwitch(
                title = "AMOLED pure black",
                body = "Use true #000000 backgrounds in dark mode for deeper contrast.",
                checked = amoledBlack,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setAmoledBlack(it)
                },
                testTag = "amoled_black_switch",
            )

            SettingsSwitch(
                title = "Haptics",
                body = "Light taps when you pinch, select, and favorite.",
                checked = hapticsOn,
                onCheckedChange = { viewModel.setHapticsEnabled(it) },
                testTag = "haptics_switch",
            )

            SectionHeader("Library")

            SettingsSwitch(
                title = "Pinch to change dates",
                body = "Pinch in for years with smaller tiles, pinch out for days with larger tiles. Midway shows months.",
                checked = pinch,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setPinchDateZoom(it)
                },
            )
            SettingsSwitch(
                title = "Original aspect ratio",
                body = "Show photos and videos in a staggered masonry gallery using their full natural proportions instead of uniform squares.",
                checked = aspect,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setKeepAspectRatio(it)
                },
                testTag = "original_aspect_ratio_switch",
            )
            SettingsSwitch(
                title = "Dates on thumbnails",
                body = "Show the capture day on each tile.",
                checked = showDates,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setShowDates(it)
                },
            )
            SettingsSwitch(
                title = "Auto-lock Hidden",
                body = "Lock the Hidden album again when you leave it.",
                checked = autoLock,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setAutoLockHidden(it)
                },
            )
            SettingsSwitch(
                title = "Autoplay videos",
                body = "Start playback as soon as you open a video.",
                checked = autoplay,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setAutoplayVideos(it)
                },
            )
            SettingsSwitch(
                title = "Confirm before delete",
                body = "Ask before sending items to the system delete flow.",
                checked = confirmDel,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setConfirmDelete(it)
                },
            )
            SettingsSwitch(
                title = "Filename in viewer",
                body = "Show the file name as a quiet caption when viewing a photo.",
                checked = showName,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setShowViewerName(it)
                },
            )
            SettingsSwitch(
                title = "Mute videos by default",
                body = "Open videos without sound until you unmute.",
                checked = muteDefault,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setMuteByDefault(it)
                },
            )
            SettingsSwitch(
                title = "Loop videos",
                body = "Replay a video automatically when it ends.",
                checked = loopVideos,
                onCheckedChange = {
                    haptics.tick()
                    viewModel.setLoopVideos(it)
                },
            )

            SectionHeader("Layout & order")

            LiquidGlassSurface(
                shape = ShapeLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS),
            ) {
                Column(modifier = Modifier.padding(SpacingTokens.L)) {
                    Text(
                        text = "Sort library",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(SpacingTokens.S))
                    SegmentedSelector(
                        options = SortOrder.entries,
                        selected = sortOrder,
                        labelOf = { if (it == SortOrder.Newest) "Newest first" else "Oldest first" },
                        tagPrefix = "sort_order",
                        onSelect = {
                            haptics.tick()
                            viewModel.setSortOrder(it)
                        },
                    )
                    Spacer(Modifier.height(SpacingTokens.L))
                    Text(
                        text = "Grid size",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(SpacingTokens.S))
                    SegmentedSelector(
                        options = GridSize.entries,
                        selected = gridSize,
                        labelOf = { it.name.lowercase().replaceFirstChar { ch -> ch.uppercase() } },
                        tagPrefix = "grid_size",
                        onSelect = {
                            haptics.tick()
                            viewModel.setGridSize(it)
                        },
                    )
                }
            }

            SectionHeader("Default grouping")

            LiquidGlassSurface(
                shape = ShapeLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS),
            ) {
                Column(modifier = Modifier.padding(vertical = SpacingTokens.XS)) {
                    DateZoom.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .selectable(
                                    selected = dateZoom == option,
                                    onClick = {
                                        haptics.tick()
                                        viewModel.setDateZoom(option)
                                    },
                                    role = Role.RadioButton,
                                )
                                .padding(horizontal = SpacingTokens.L, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = dateZoom == option, onClick = null)
                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                Text(
                                    text = when (option) {
                                        DateZoom.Years -> "Years"
                                        DateZoom.Months -> "Months"
                                        DateZoom.Days -> "Days"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = when (option) {
                                        DateZoom.Years -> "Small tiles, grouped by year"
                                        DateZoom.Months -> "Medium tiles, grouped by month"
                                        DateZoom.Days -> "Larger tiles, grouped by day"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            SectionHeader("Library actions & stats")

            LiquidGlassSurface(
                shape = ShapeLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS),
            ) {
                Column(modifier = Modifier.padding(SpacingTokens.L)) {
                    Text(
                        text = "${stats.first} photos · ${stats.second} videos · ${stats.third.formatBytes()}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(SpacingTokens.S))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveButton(
                            onClick = { viewModel.openShuffle() },
                            modifier = Modifier.testTag("shuffle_library_button"),
                        ) { Text("Shuffle library") }
                    }
                    Spacer(Modifier.height(SpacingTokens.XS))
                    TextButton(onClick = { viewModel.clearRecentlyViewed() }) { Text("Clear recently viewed") }
                    TextButton(onClick = { viewModel.clearWatchedReels() }) { Text("Reset Reels progress") }
                    TextButton(onClick = { viewModel.unhideAll() }) { Text("Unhide all items") }
                }
            }

            SectionHeader("Hidden album lock")

            LiquidGlassSurface(
                shape = ShapeLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS),
            ) {
                Column(modifier = Modifier.padding(SpacingTokens.L)) {
                    Text(
                        text = if (hiddenPin.isBlank()) {
                            "Set a PIN to lock the Hidden album."
                        } else {
                            "Hidden album is locked with a PIN."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinInput = it
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveButton(
                            onClick = {
                                if (pinInput.length >= 4) {
                                    viewModel.setHiddenPin(pinInput)
                                    pinInput = ""
                                    haptics.confirm()
                                }
                            },
                            enabled = pinInput.length >= 4,
                            modifier = Modifier.testTag("save_pin_button"),
                        ) { Text(if (hiddenPin.isBlank()) "Set PIN" else "Change PIN") }
                        TextButton(
                            onClick = {
                                viewModel.setHiddenPin("")
                                pinInput = ""
                            },
                            enabled = hiddenPin.isNotBlank(),
                        ) { Text("Remove") }
                    }
                }
            }

            SectionHeader("About")

            Text(
                text = "Luma keeps photos and videos on this device. Pinch the library to move between years, months, and days without scaling the whole screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = 20.dp,
            end = 20.dp,
            top = SpacingTokens.L,
            bottom = SpacingTokens.XS,
        ),
    )
}

@Composable
private fun <T> SegmentedSelector(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    tagPrefix: String,
    onSelect: (T) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selected
            val shape = getSegmentShape(index = index, count = options.size)
            val bg by animateColorAsState(
                targetValue = if (isSelected) scheme.primary else scheme.surfaceContainerHighest.copy(alpha = 0.72f),
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "segment-bg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) scheme.onPrimary else scheme.onSurface,
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "segment-fg",
            )
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .pressScale(interactionSource = interaction, pressedScale = 0.96f)
                    .clip(shape)
                    .background(bg)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 10.dp, horizontal = 8.dp)
                    .testTag("${tagPrefix}_$index"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DynamicPalettePill(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val ringColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "dynamic-ring",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(56.dp),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .pressScale(interactionSource = interaction, pressedScale = 0.92f)
                .size(52.dp)
                .clip(ShapeFull)
                .border(2.dp, ringColor, ShapeFull)
                .padding(4.dp)
                .clip(ShapeFull)
                .background(scheme.primaryContainer)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .testTag("palette_dynamic"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.AutoAwesome,
                contentDescription = "Dynamic system color",
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = "Dynamic",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    LiquidGlassSurface(
        shape = ShapeLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.XS)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpacingTokens.L, vertical = SpacingTokens.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
