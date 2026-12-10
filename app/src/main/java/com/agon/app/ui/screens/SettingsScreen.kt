package com.agon.app.ui.screens


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.agon.app.data.formatBytes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.DateZoom
import com.agon.app.data.GridSize
import com.agon.app.data.SortOrder
import com.agon.app.data.ThemeMode
import com.agon.app.ui.components.LumaWordmark
import com.agon.app.ui.components.rememberLumaHaptics
import com.agon.app.ui.motion.lumaSpring
import com.agon.app.viewmodel.GalleryViewModel

@Composable
fun SettingsScreen(viewModel: GalleryViewModel) {
    val pinch by viewModel.pinchDateZoom.collectAsStateWithLifecycle()
    val aspect by viewModel.keepAspectRatio.collectAsStateWithLifecycle()
    val dateZoom by viewModel.dateZoom.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val hapticsOn by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val hiddenPin by viewModel.hiddenPin.collectAsStateWithLifecycle()
    val haptics = rememberLumaHaptics()
    var pinInput by remember { mutableStateOf("") }
    val stats = remember { viewModel.libraryStats() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(bottom = 120.dp)),
    ) {
        LumaWordmark(
            subtitle = "Settings",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        ThemeMode.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = themeMode == option,
                        onClick = {
                            haptics.tick()
                            viewModel.setThemeMode(option)
                        },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = themeMode == option, onClick = null)
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        SettingsSwitch(
            title = "Haptics",
            body = "Light taps when you pinch, select, and favorite.",
            checked = hapticsOn,
            onCheckedChange = {
                viewModel.setHapticsEnabled(it)
            },
        )
        Text(
            text = "Library",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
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
            body = "Keep each photo’s genuine proportions instead of cropping to a square.",
            checked = aspect,
            onCheckedChange = {
                haptics.tick()
                viewModel.setKeepAspectRatio(it)
            },
        )
        val showDates by viewModel.showDates.collectAsStateWithLifecycle()
        val autoLock by viewModel.autoLockHidden.collectAsStateWithLifecycle()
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
        TextButton(onClick = { viewModel.openShuffle() }) { Text("Shuffle library") }
        val autoplay by viewModel.autoplayVideos.collectAsStateWithLifecycle()
        val confirmDel by viewModel.confirmDelete.collectAsStateWithLifecycle()
        val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
        val gridSize by viewModel.gridSize.collectAsStateWithLifecycle()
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
        val showName by viewModel.showViewerName.collectAsStateWithLifecycle()
        val muteDefault by viewModel.muteByDefault.collectAsStateWithLifecycle()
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
        val loopVideos by viewModel.loopVideos.collectAsStateWithLifecycle()
        SettingsSwitch(
            title = "Loop videos",
            body = "Replay a video automatically when it ends.",
            checked = loopVideos,
            onCheckedChange = {
                haptics.tick()
                viewModel.setLoopVideos(it)
            },
        )
        Text(
            text = "Sort library",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
        )
        SortOrder.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = sortOrder == option,
                        onClick = {
                            haptics.tick()
                            viewModel.setSortOrder(option)
                        },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = sortOrder == option, onClick = null)
                Text(
                    text = if (option == SortOrder.Newest) "Newest first" else "Oldest first",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        Text(
            text = "Grid size",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
        )
        GridSize.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = gridSize == option,
                        onClick = {
                            haptics.tick()
                            viewModel.setGridSize(option)
                        },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = gridSize == option, onClick = null)
                Text(
                    text = option.name.lowercase().replaceFirstChar { it.uppercase() },
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        Text(
            text = "Default grouping",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
        )
        DateZoom.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = dateZoom == option,
                        onClick = {
                            haptics.tick()
                            viewModel.setDateZoom(option)
                        },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = dateZoom == option,
                    onClick = null,
                )
                Column(modifier = Modifier.padding(start = 8.dp)) {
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
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Library stats",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Text(
            text = "${stats.first} photos · ${stats.second} videos · ${stats.third.formatBytes()}",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        TextButton(onClick = { viewModel.clearRecentlyViewed() }) { Text("Clear recently viewed") }
        TextButton(onClick = { viewModel.clearWatchedReels() }) { Text("Reset Reels progress") }
        TextButton(onClick = { viewModel.unhideAll() }) { Text("Unhide all items") }
        Text(
            text = "Hidden album lock",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
        )
        Text(
            text = if (hiddenPin.isBlank()) "Set a PIN to lock the Hidden album." else "Hidden album is locked with a PIN.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        OutlinedTextField(
            value = pinInput,
            onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            label = { Text("PIN") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            Button(
                onClick = {
                    if (pinInput.length >= 4) {
                        viewModel.setHiddenPin(pinInput)
                        pinInput = ""
                        haptics.confirm()
                    }
                },
                enabled = pinInput.length >= 4,
            ) { Text(if (hiddenPin.isBlank()) "Set PIN" else "Change PIN") }
            TextButton(
                onClick = {
                    viewModel.setHiddenPin("")
                    pinInput = ""
                },
                enabled = hiddenPin.isNotBlank(),
            ) { Text("Remove") }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "About",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Text(
            text = "Luma keeps photos and videos on this device. Pinch the library to move between years, months, and days without scaling the whole screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
